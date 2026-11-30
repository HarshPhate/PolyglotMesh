package com.polyglotmesh.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload to cancel a running execution by requestId.
 */
public record StopExecutionRequest(
        @NotBlank(message = "requestId is required")
        String requestId
) {
}
