package com.polyglotmesh.dto;

import java.util.List;
import java.util.Map;

/**
 * Real-time execution and JVM memory metrics returned by GET /api/metrics.
 */
public record MetricsSummaryDto(
        long totalExecutions,
        long successfulExecutions,
        long failedExecutions,
        double averageExecutionTimeMs,
        Map<String, LanguageMetricsDto> byLanguage,
        long jvmHeapUsedBytes,
        long jvmHeapMaxBytes,
        long jvmNonHeapUsedBytes,
        int activeExecutions,
        List<ExecutionHistoryDto> recentHistory,
        String measurementNote
) {
    public record LanguageMetricsDto(
            long count,
            long successCount,
            long failureCount,
            double averageExecutionTimeMs
    ) {
    }
}
