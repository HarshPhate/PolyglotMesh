package com.polyglotmesh.dto;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error payload returned by GlobalExceptionHandler.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details
) {
}
