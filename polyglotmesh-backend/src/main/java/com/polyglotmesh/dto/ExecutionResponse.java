package com.polyglotmesh.dto;

import java.time.Instant;

/**
 * Structured execution result returned by the PolyglotMesh execution API.
 */
public record ExecutionResponse(
        String requestId,
        String language,
        boolean success,
        String output,
        String error,
        String errorType,
        long executionTimeMs,
        long executionTimeNanos,
        boolean cancelled,
        String isolationMode,
        Instant timestamp
) {
}
