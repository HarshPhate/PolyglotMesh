package com.polyglotmesh.config;

import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Configures dedicated bounded worker pools so CPU-bound polyglot executions
 * never block WebFlux Netty event-loop threads.
 */
@Configuration
public class SchedulerConfig {

    private ThreadPoolExecutor executionExecutor;
    private ScheduledExecutorService watchdogScheduler;

    @Bean(name = "polyglotExecutionScheduler")
    public Scheduler polyglotExecutionScheduler(ExecutionProperties properties) {
        int threads = Math.max(2, properties.getWorkerThreads());
        int queueCapacity = Math.max(8, properties.getMaxQueuedTasks());
        AtomicInteger counter = new AtomicInteger(1);

        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "polyglot-worker-" + counter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };

        this.executionExecutor = new ThreadPoolExecutor(
                threads,
                threads,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                factory,
                new ThreadPoolExecutor.AbortPolicy()
        );
        return Schedulers.fromExecutorService(this.executionExecutor, "polyglot-execution");
    }

    @Bean(name = "executionWatchdogScheduler")
    public ScheduledExecutorService executionWatchdogScheduler() {
        AtomicInteger counter = new AtomicInteger(1);
        this.watchdogScheduler = Executors.newScheduledThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "polyglot-watchdog-" + counter.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        });
        return this.watchdogScheduler;
    }

    @PreDestroy
    public void shutdownPools() {
        if (executionExecutor != null) {
            executionExecutor.shutdownNow();
        }
        if (watchdogScheduler != null) {
            watchdogScheduler.shutdownNow();
        }
    }
}
