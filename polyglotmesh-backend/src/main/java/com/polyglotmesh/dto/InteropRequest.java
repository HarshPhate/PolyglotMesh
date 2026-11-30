package com.polyglotmesh.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for demonstrating zero-JSON Java -> Python -> JavaScript data interoperability.
 */
public record InteropRequest(
        @NotNull(message = "price is required")
        @DecimalMin(value = "0.0", message = "price must be non-negative")
        Double price,
        @NotNull(message = "discount is required")
        @DecimalMin(value = "0.0", message = "discount must be non-negative")
        @DecimalMax(value = "100.0", message = "discount must not exceed 100")
        Double discount,
        String pythonCode,
        String jsCode
) {
}
