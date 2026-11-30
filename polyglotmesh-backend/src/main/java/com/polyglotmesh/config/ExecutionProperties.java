package com.polyglotmesh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Externalized configuration for polyglot code execution and sandbox limits.
 */
@Component
@ConfigurationProperties(prefix = "polyglotmesh.execution")
public class ExecutionProperties {

    private long timeoutMs = 5000L;
    private long statementLimit = 500_000L;
    private int maxCodeBytes = 65_536;
    private int maxOutputBytes = 131_072;
    private int workerThreads = 4;
    private int maxQueuedTasks = 64;
    private boolean containerIsolationEnabled = false;
    private String containerWorkerImage = "ghcr.io/graalvm/jdk-community:21";
    private String benchmarkServiceUrl = "http://localhost:8090";

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public long getStatementLimit() {
        return statementLimit;
    }

    public void setStatementLimit(long statementLimit) {
        this.statementLimit = statementLimit;
    }

    public int getMaxCodeBytes() {
        return maxCodeBytes;
    }

    public void setMaxCodeBytes(int maxCodeBytes) {
        this.maxCodeBytes = maxCodeBytes;
    }

    public int getMaxOutputBytes() {
        return maxOutputBytes;
    }

    public void setMaxOutputBytes(int maxOutputBytes) {
        this.maxOutputBytes = maxOutputBytes;
    }

    public int getWorkerThreads() {
        return workerThreads;
    }

    public void setWorkerThreads(int workerThreads) {
        this.workerThreads = workerThreads;
    }

    public int getMaxQueuedTasks() {
        return maxQueuedTasks;
    }

    public void setMaxQueuedTasks(int maxQueuedTasks) {
        this.maxQueuedTasks = maxQueuedTasks;
    }

    public boolean isContainerIsolationEnabled() {
        return containerIsolationEnabled;
    }

    public void setContainerIsolationEnabled(boolean containerIsolationEnabled) {
        this.containerIsolationEnabled = containerIsolationEnabled;
    }

    public String getContainerWorkerImage() {
        return containerWorkerImage;
    }

    public void setContainerWorkerImage(String containerWorkerImage) {
        this.containerWorkerImage = containerWorkerImage;
    }

    public String getBenchmarkServiceUrl() {
        return benchmarkServiceUrl;
    }

    public void setBenchmarkServiceUrl(String benchmarkServiceUrl) {
        this.benchmarkServiceUrl = benchmarkServiceUrl;
    }
}
