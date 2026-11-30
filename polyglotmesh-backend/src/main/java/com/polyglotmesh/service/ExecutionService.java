package com.polyglotmesh.service;

import com.polyglotmesh.config.ExecutionProperties;
import com.polyglotmesh.dto.ExecutionRequest;
import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.dto.InteropRequest;
import com.polyglotmesh.dto.InteropResponse;
import com.polyglotmesh.dto.StopExecutionResponse;
import com.polyglotmesh.exception.ExecutionValidationException;
import com.polyglotmesh.execution.LanguageExecutor;
import com.polyglotmesh.execution.PolyglotInteropService;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;
import com.polyglotmesh.sandbox.ActiveExecutionRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Coordinates input validation, language executor dispatch, bounded worker scheduling,
 * and independent execution cancellation by requestId.
 */
@Service
public class ExecutionService {

    private final Map<SupportedLanguage, LanguageExecutor> executors;
    private final ExecutionProperties properties;
    private final ActiveExecutionRegistry activeExecutionRegistry;
    private final PolyglotInteropService interopService;
    private final Scheduler executionScheduler;

    public ExecutionService(
            List<LanguageExecutor> executorList,
            ExecutionProperties properties,
            ActiveExecutionRegistry activeExecutionRegistry,
            PolyglotInteropService interopService,
            @Qualifier("polyglotExecutionScheduler") Scheduler executionScheduler
    ) {
        Map<SupportedLanguage, LanguageExecutor> map = new EnumMap<>(SupportedLanguage.class);
        for (LanguageExecutor executor : executorList) {
            map.put(executor.supportedLanguage(), executor);
        }
        this.executors = Map.copyOf(map);
        this.properties = properties;
        this.activeExecutionRegistry = activeExecutionRegistry;
        this.interopService = interopService;
        this.executionScheduler = executionScheduler;
    }

    public Mono<ExecutionResponse> execute(ExecutionRequest request) {
        SupportedLanguage language = SupportedLanguage.fromString(request.language());
        IsolationMode isolationMode = IsolationMode.fromString(request.isolationMode());
        validateCodeSize(request.code());

        String requestId = (request.requestId() == null || request.requestId().isBlank())
                ? UUID.randomUUID().toString()
                : request.requestId().trim();

        LanguageExecutor executor = executors.get(language);
        if (executor == null) {
            return Mono.error(new ExecutionValidationException("No executor registered for language: " + language.id()));
        }

        return Mono.fromCallable(() -> executor.execute(requestId, request.code(), isolationMode))
                .subscribeOn(executionScheduler);
    }

    public Mono<StopExecutionResponse> stopExecution(String requestId) {
        boolean stopped = activeExecutionRegistry.cancel(requestId.trim());
        String message = stopped
                ? "Cancellation signal sent to execution " + requestId
                : "No active execution found for requestId " + requestId;
        return Mono.just(new StopExecutionResponse(requestId, stopped, message));
    }

    public Mono<InteropResponse> executeInterop(InteropRequest request) {
        return Mono.fromCallable(() -> interopService.executeSharedPricingInterop(request))
                .subscribeOn(executionScheduler);
    }

    private void validateCodeSize(String code) {
        int byteSize = code.getBytes(StandardCharsets.UTF_8).length;
        if (byteSize > properties.getMaxCodeBytes()) {
            throw new ExecutionValidationException(
                    "Code payload (" + byteSize + " bytes) exceeds maximum allowed limit of "
                            + properties.getMaxCodeBytes() + " bytes."
            );
        }
    }
}
