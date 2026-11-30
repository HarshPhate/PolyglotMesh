package com.polyglotmesh.dto;

import java.util.Map;

/**
 * Response summarizing live Java HashMap sharing across GraalPy and GraalJS without JSON serialization.
 */
public record InteropResponse(
        boolean success,
        Map<String, Object> initialJavaMap,
        Double pythonDiscountedPrice,
        String pythonOutput,
        Object jsFinalResult,
        String jsOutput,
        Map<String, Object> finalJavaMap,
        long executionTimeMs,
        String error,
        String interopMechanism
) {
}
