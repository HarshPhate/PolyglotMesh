package com.polyglotmesh.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Request DTO to run a real comparison benchmark between direct GraalVM execution
 * and an external HTTP-based execution service.
 */
public record BenchmarkRequest(
        @NotBlank(message = "language is required")
        String language,
        @Min(value = 1, message = "iterations must be at least 1")
        @Max(value = 50, message = "iterations must not exceed 50")
        int iterations,
        String code
) {
}
