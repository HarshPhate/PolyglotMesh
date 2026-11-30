package com.polyglotmesh.controller;

import com.polyglotmesh.execution.Phase1PolyglotVerifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final Phase1PolyglotVerifier verifier;

    public HealthController(Phase1PolyglotVerifier verifier) {
        this.verifier = verifier;
    }

    @GetMapping
    public Mono<Map<String, Object>> health() {
        return Mono.fromCallable(() -> Map.<String, Object>of(
                "status", "UP",
                "runtime", verifier.inspectRuntime()
        )).subscribeOn(Schedulers.boundedElastic());
    }
}
