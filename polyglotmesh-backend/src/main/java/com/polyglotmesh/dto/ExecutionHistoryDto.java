package com.polyglotmesh.dto;

import java.time.Instant;

/**
 * DTO representing a historical code execution record.
 */
public record ExecutionHistoryDto(
        String id,
        String requestId,
        String language,
        boolean success,
        String outputPreview,
        String error,
        String errorType,
        long executionTimeMs,
        long executionTimeNanos,
        boolean cancelled,
        String isolationMode,
        Instant executedAt
) {
}
