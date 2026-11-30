package com.polyglotmesh.exception;

import com.polyglotmesh.dto.ApiErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

/**
 * Centralized reactive exception handler returning sanitized error responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            WebExchangeBindException ex,
            ServerHttpRequest request
    ) {
        List<String> details = ex.getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Validation Failed",
                "Request body failed validation.", request, details);
    }

    @ExceptionHandler(ExecutionValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleExecutionValidation(
            ExecutionValidationException ex,
            ServerHttpRequest request
    ) {
        return build(HttpStatus.BAD_REQUEST, "Invalid Execution Request",
                ex.getMessage(), request, List.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            ResourceNotFoundException ex,
            ServerHttpRequest request
    ) {
        return build(HttpStatus.NOT_FOUND, "Resource Not Found",
                ex.getMessage(), request, List.of());
    }

    @ExceptionHandler(RejectedExecutionException.class)
    public ResponseEntity<ApiErrorResponse> handleBackpressure(
            RejectedExecutionException ex,
            ServerHttpRequest request
    ) {
        return build(HttpStatus.TOO_MANY_REQUESTS, "Execution Queue Full",
                "Execution workers are currently at capacity. Please retry shortly.", request, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception ex,
            ServerHttpRequest request
    ) {
        log.error("Unhandled exception on path {}", request.getPath().value(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error",
                "An unexpected error occurred.", request, List.of());
    }

    private ResponseEntity<ApiErrorResponse> build(
            HttpStatus status,
            String error,
            String message,
            ServerHttpRequest request,
            List<String> details
    ) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                error,
                message,
                request.getPath().value(),
                details
        );
        return ResponseEntity.status(status).body(body);
    }
}
