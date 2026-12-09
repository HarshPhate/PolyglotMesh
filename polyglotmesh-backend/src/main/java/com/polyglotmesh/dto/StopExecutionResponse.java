package com.polyglotmesh.dto;

/**
 * Result of a cancellation attempt for a running execution.
 */
public record StopExecutionResponse(
        String requestId,
        boolean stopped,
        String message
) {
}
