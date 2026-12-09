package com.polyglotmesh.dto;

import java.time.Instant;

/**
 * Response DTO representing a saved script without exposing the MongoDB entity directly.
 */
public record ScriptResponse(
        String id,
        String name,
        String language,
        String code,
        String description,
        Instant createdAt,
        Instant updatedAt
) {
}
