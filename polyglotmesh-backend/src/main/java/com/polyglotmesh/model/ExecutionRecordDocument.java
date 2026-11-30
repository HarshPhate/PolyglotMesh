package com.polyglotmesh.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * MongoDB entity storing historical code execution records for audit and analytics.
 */
@Document(collection = "execution_history")
public class ExecutionRecordDocument {

    @Id
    private String id;
    private String requestId;
    private String language;
    private boolean success;
    private String outputPreview;
    private String error;
    private String errorType;
    private long executionTimeMs;
    private long executionTimeNanos;
    private boolean cancelled;
    private String isolationMode;
    private Instant executedAt;

    public ExecutionRecordDocument() {
    }

    public ExecutionRecordDocument(
            String id,
            String requestId,
            String language,
            boolean success,
            String outputPreview,
            String error,
            String errorType,
            long executionTimeMs,
            long executionTimeNanos,
            boolean cancelled,
            String isolationMode,
            Instant executedAt
    ) {
        this.id = id;
        this.requestId = requestId;
        this.language = language;
        this.success = success;
        this.outputPreview = outputPreview;
        this.error = error;
        this.errorType = errorType;
        this.executionTimeMs = executionTimeMs;
        this.executionTimeNanos = executionTimeNanos;
        this.cancelled = cancelled;
        this.isolationMode = isolationMode;
        this.executedAt = executedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getOutputPreview() {
        return outputPreview;
    }

    public void setOutputPreview(String outputPreview) {
        this.outputPreview = outputPreview;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getErrorType() {
        return errorType;
    }

    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public void setExecutionTimeMs(long executionTimeMs) {
        this.executionTimeMs = executionTimeMs;
    }

    public long getExecutionTimeNanos() {
        return executionTimeNanos;
    }

    public void setExecutionTimeNanos(long executionTimeNanos) {
        this.executionTimeNanos = executionTimeNanos;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public String getIsolationMode() {
        return isolationMode;
    }

    public void setIsolationMode(String isolationMode) {
        this.isolationMode = isolationMode;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(Instant executedAt) {
        this.executedAt = executedAt;
    }
}
