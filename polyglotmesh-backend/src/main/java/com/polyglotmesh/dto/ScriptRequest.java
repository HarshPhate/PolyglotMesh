package com.polyglotmesh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating a saved script.
 */
public record ScriptRequest(
        @NotBlank(message = "Script name is required")
        @Size(max = 120, message = "Script name must be at most 120 characters")
        String name,
        @NotBlank(message = "Language is required")
        String language,
        @NotBlank(message = "Source code must not be blank")
        String code,
        @Size(max = 500, message = "Description must be at most 500 characters")
        String description
) {
}
