package com.polyglotmesh.controller;

import com.polyglotmesh.dto.ExecutionRequest;
import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.dto.InteropRequest;
import com.polyglotmesh.dto.InteropResponse;
import com.polyglotmesh.dto.StopExecutionRequest;
import com.polyglotmesh.dto.StopExecutionResponse;
import com.polyglotmesh.service.ExecutionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * REST endpoints for running, cancelling, and interoperating polyglot code executions.
 */
@RestController
@RequestMapping("/api/execution")
public class ExecutionController {

    private final ExecutionService executionService;

    public ExecutionController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/run")
    public Mono<ExecutionResponse> run(@Valid @RequestBody ExecutionRequest request) {
        return executionService.execute(request);
    }

    @PostMapping("/stop")
    public Mono<StopExecutionResponse> stop(@Valid @RequestBody StopExecutionRequest request) {
        return executionService.stopExecution(request.requestId());
    }

    @PostMapping("/interop")
    public Mono<InteropResponse> interop(@Valid @RequestBody InteropRequest request) {
        return executionService.executeInterop(request);
    }
}
