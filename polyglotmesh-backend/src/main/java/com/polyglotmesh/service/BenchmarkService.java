package com.polyglotmesh.service;

import com.polyglotmesh.config.ExecutionProperties;
import com.polyglotmesh.dto.BenchmarkRequest;
import com.polyglotmesh.dto.BenchmarkResponse;
import com.polyglotmesh.dto.ExecutionRequest;
import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.execution.LanguageExecutor;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runs genuine benchmarks comparing direct GraalVM execution against an optional
 * external HTTP benchmark service. Never fabricates results.
 */
@Service
public class BenchmarkService {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkService.class);

    private static final Map<SupportedLanguage, String> DEFAULT_BENCHMARK_CODE;

    static {
        Map<SupportedLanguage, String> m = new EnumMap<>(SupportedLanguage.class);
        m.put(SupportedLanguage.PYTHON, "result = sum(i * i for i in range(1000))\nprint(result)");
        m.put(SupportedLanguage.JS, "let s = 0; for(let i=0;i<1000;i++) s += i*i; s;");
        m.put(SupportedLanguage.JAVA, "int s=0; for(int i=0;i<1000;i++) s+=i*i; System.out.println(s);");
        DEFAULT_BENCHMARK_CODE = Collections.unmodifiableMap(m);
    }

    private final Map<SupportedLanguage, LanguageExecutor> executors;
    private final ExecutionProperties properties;
    private final WebClient benchmarkWebClient;
    private final Scheduler executionScheduler;

    public BenchmarkService(
            List<LanguageExecutor> executorList,
            ExecutionProperties properties,
            @Qualifier("polyglotExecutionScheduler") Scheduler executionScheduler) {
        Map<SupportedLanguage, LanguageExecutor> map = new EnumMap<>(SupportedLanguage.class);
        for (LanguageExecutor e : executorList) {
            map.put(e.supportedLanguage(), e);
        }
        this.executors = Map.copyOf(map);
        this.properties = properties;
        this.executionScheduler = executionScheduler;
        this.benchmarkWebClient = WebClient.builder()
                .baseUrl(properties.getBenchmarkServiceUrl())
                .build();
    }

    public Mono<BenchmarkResponse> runBenchmark(BenchmarkRequest request) {
        SupportedLanguage language = SupportedLanguage.fromString(request.language());
        String code = (request.code() == null || request.code().isBlank())
                ? DEFAULT_BENCHMARK_CODE.getOrDefault(language, "print('benchmark')")
                : request.code();

        return Mono.fromCallable(() -> runDirectBenchmark(language, code, request.iterations()))
                .subscribeOn(executionScheduler)
                .flatMap(directResult -> fetchHttpBenchmarkResult(request, code)
                        .map(httpResult -> buildResponse(request, language, directResult, httpResult))
                        .onErrorReturn(buildResponse(request, language, directResult,
                                unavailable("HTTP benchmark service not reachable: " + properties.getBenchmarkServiceUrl())))
                );
    }

    private BenchmarkResponse.TargetBenchmarkResult runDirectBenchmark(
            SupportedLanguage language, String code, int iterations) {
        LanguageExecutor executor = executors.get(language);
        if (executor == null) {
            return unavailable("No executor for language: " + language.id());
        }
        List<Long> timings = new ArrayList<>(iterations);
        int successCount = 0;
        for (int i = 0; i < iterations; i++) {
            String reqId = "bench-" + UUID.randomUUID();
            ExecutionResponse resp = executor.execute(reqId, code, IsolationMode.GRAAL_CONTEXT);
            if (resp.success()) {
                timings.add(resp.executionTimeMs());
                successCount++;
            }
        }
        return computeStats(timings, successCount);
    }

    private Mono<BenchmarkResponse.TargetBenchmarkResult> fetchHttpBenchmarkResult(
            BenchmarkRequest request, String code) {
        ExecutionRequest httpReq = new ExecutionRequest(request.language(), code);
        List<Long> timings = new ArrayList<>();
        final int[] successCount = {0};

        return Mono.fromCallable(() -> {
            for (int i = 0; i < request.iterations(); i++) {
                try {
                    long start = System.nanoTime();
                    benchmarkWebClient.post()
                            .uri("/api/execution/run")
                            .bodyValue(httpReq)
                            .retrieve()
                            .bodyToMono(ExecutionResponse.class)
                            .block();
                    long elapsed = (System.nanoTime() - start) / 1_000_000L;
                    timings.add(elapsed);
                    successCount[0]++;
                } catch (Exception ex) {
                    log.debug("HTTP benchmark iteration {} failed: {}", i, ex.getMessage());
                }
            }
            return computeStats(timings, successCount[0]);
        }).subscribeOn(executionScheduler);
    }

    private BenchmarkResponse.TargetBenchmarkResult computeStats(List<Long> timings, int successCount) {
        if (timings.isEmpty()) {
            return new BenchmarkResponse.TargetBenchmarkResult(true, 0, 0, 0, 0, 0, 0, "No successful iterations.");
        }
        List<Long> sorted = new ArrayList<>(timings);
        Collections.sort(sorted);
        double total = sorted.stream().mapToLong(Long::longValue).sum();
        double avg = total / sorted.size();
        double min = sorted.get(0);
        double max = sorted.get(sorted.size() - 1);
        int p95idx = (int) Math.ceil(0.95 * sorted.size()) - 1;
        double p95 = sorted.get(Math.min(p95idx, sorted.size() - 1));
        return new BenchmarkResponse.TargetBenchmarkResult(true, total, avg, min, max, p95, successCount, null);
    }

    private BenchmarkResponse.TargetBenchmarkResult unavailable(String reason) {
        return new BenchmarkResponse.TargetBenchmarkResult(false, 0, 0, 0, 0, 0, 0, reason);
    }

    private BenchmarkResponse buildResponse(
            BenchmarkRequest request,
            SupportedLanguage language,
            BenchmarkResponse.TargetBenchmarkResult direct,
            BenchmarkResponse.TargetBenchmarkResult http) {
        Double speedup = null;
        if (direct.available() && http.available()
                && http.averageTimeMs() > 0 && direct.averageTimeMs() > 0) {
            speedup = http.averageTimeMs() / direct.averageTimeMs();
        }
        return new BenchmarkResponse(
                language.id(),
                request.iterations(),
                direct,
                http,
                speedup,
                Instant.now(),
                "All timings are real wall-clock measurements. "
                + "HTTP results include network + serialization overhead."
        );
    }
}
