package com.polyglotmesh.sandbox;

import org.graalvm.polyglot.Context;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tracks active executions by requestId so both automatic timeouts and user-initiated
 * POST /api/execution/stop calls can forcibly terminate runaway executions.
 */
@Component
public class ActiveExecutionRegistry {

    private static final Logger log = LoggerFactory.getLogger(ActiveExecutionRegistry.class);

    private final ScheduledExecutorService watchdogScheduler;
    private final ConcurrentHashMap<String, ExecutionHandle> activeExecutions = new ConcurrentHashMap<>();

    public ActiveExecutionRegistry(
            @Qualifier("executionWatchdogScheduler") ScheduledExecutorService watchdogScheduler
    ) {
        this.watchdogScheduler = watchdogScheduler;
    }

    public ExecutionHandle registerContext(String requestId, Context context, long timeoutMs) {
        return register(requestId, () -> {
            try {
                context.close(true);
            } catch (Exception ex) {
                log.debug("Context close(true) for request {} threw: {}", requestId, ex.getMessage());
            }
        }, timeoutMs);
    }

    public ExecutionHandle registerProcess(String requestId, Process process, long timeoutMs) {
        return register(requestId, () -> {
            try {
                process.descendants().forEach(ProcessHandle::destroyForcibly);
                process.destroyForcibly();
            } catch (Exception ex) {
                log.debug("Process termination for request {} threw: {}", requestId, ex.getMessage());
            }
        }, timeoutMs);
    }

    private ExecutionHandle register(String requestId, Runnable cancelAction, long timeoutMs) {
        ExecutionHandle handle = new ExecutionHandle(cancelAction);
        activeExecutions.put(requestId, handle);

        ScheduledFuture<?> future = watchdogScheduler.schedule(() -> {
            if (handle.markTimedOut()) {
                log.warn("Execution {} exceeded timeout of {} ms; cancelling.", requestId, timeoutMs);
                cancelAction.run();
            }
        }, Math.max(100L, timeoutMs), TimeUnit.MILLISECONDS);

        handle.attachWatchdog(future);
        return handle;
    }

    public boolean cancel(String requestId) {
        ExecutionHandle handle = activeExecutions.get(requestId);
        if (handle == null) {
            return false;
        }
        if (handle.markManuallyCancelled()) {
            handle.runCancel();
        }
        return true;
    }

    public void unregister(String requestId) {
        ExecutionHandle handle = activeExecutions.remove(requestId);
        if (handle != null) {
            handle.cancelWatchdog();
        }
    }

    public int activeCount() {
        return activeExecutions.size();
    }

    public static final class ExecutionHandle {
        private final Runnable cancelAction;
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private final AtomicBoolean timedOut = new AtomicBoolean(false);
        private volatile ScheduledFuture<?> watchdogFuture;

        private ExecutionHandle(Runnable cancelAction) {
            this.cancelAction = cancelAction;
        }

        private void attachWatchdog(ScheduledFuture<?> future) {
            this.watchdogFuture = future;
        }

        private boolean markTimedOut() {
            if (cancelled.compareAndSet(false, true)) {
                timedOut.set(true);
                return true;
            }
            return false;
        }

        private boolean markManuallyCancelled() {
            return cancelled.compareAndSet(false, true);
        }

        private void runCancel() {
            cancelAction.run();
        }

        private void cancelWatchdog() {
            ScheduledFuture<?> future = this.watchdogFuture;
            if (future != null) {
                future.cancel(false);
            }
        }

        public boolean isCancelled() {
            return cancelled.get();
        }

        public boolean isTimedOut() {
            return timedOut.get();
        }
    }
}
