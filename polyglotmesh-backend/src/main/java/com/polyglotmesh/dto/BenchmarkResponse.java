package com.polyglotmesh.dto;

import java.time.Instant;

/**
 * Genuine benchmark measurement comparing Direct GraalVM execution against a separate HTTP service.
 */
public record BenchmarkResponse(
        String language,
        int iterations,
        TargetBenchmarkResult directGraalVm,
        TargetBenchmarkResult httpMicroservice,
        Double speedupFactor,
        Instant measuredAt,
        String measurementNote
) {
    public record TargetBenchmarkResult(
            boolean available,
            double totalTimeMs,
            double averageTimeMs,
            double minTimeMs,
            double maxTimeMs,
            double p95TimeMs,
            int successCount,
            String error
    ) {
    }
}
