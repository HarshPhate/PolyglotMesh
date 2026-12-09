package com.polyglotmesh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for executing code via POST /api/execution/run.
 */
public record ExecutionRequest(
        String requestId,
        @NotBlank(message = "language is required")
        @Size(max = 32, message = "language must be at most 32 characters")
        String language,
        @NotBlank(message = "code must not be empty")
        String code,
        String isolationMode
) {
    public ExecutionRequest(String language, String code) {
        this(null, language, code, null);
    }
}
