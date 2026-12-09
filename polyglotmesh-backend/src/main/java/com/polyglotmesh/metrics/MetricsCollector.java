package com.polyglotmesh.metrics;

import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.model.ExecutionRecordDocument;
import com.polyglotmesh.repository.ReactiveExecutionHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Collects real execution metrics in memory and persists records to MongoDB.
 * Memory counters reset on restart; MongoDB provides durable history.
 */
@Component
public class MetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(MetricsCollector.class);

    private final ReactiveExecutionHistoryRepository historyRepository;

    private final LongAdder totalExecutions = new LongAdder();
    private final LongAdder successfulExecutions = new LongAdder();
    private final LongAdder failedExecutions = new LongAdder();
    private final LongAdder totalExecutionTimeMs = new LongAdder();

    private final ConcurrentHashMap<String, LongAdder> countByLanguage = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LongAdder> successByLanguage = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LongAdder> timeByLanguage = new ConcurrentHashMap<>();

    private static final int OUTPUT_PREVIEW_MAX = 300;

    public MetricsCollector(ReactiveExecutionHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    public void record(ExecutionResponse response) {
        totalExecutions.increment();
        totalExecutionTimeMs.add(response.executionTimeMs());

        String lang = response.language();
        countByLanguage.computeIfAbsent(lang, k -> new LongAdder()).increment();
        timeByLanguage.computeIfAbsent(lang, k -> new LongAdder()).add(response.executionTimeMs());

        if (response.success()) {
            successfulExecutions.increment();
            successByLanguage.computeIfAbsent(lang, k -> new LongAdder()).increment();
        } else {
            failedExecutions.increment();
        }

        String preview = response.output() == null ? ""
                : response.output().length() > OUTPUT_PREVIEW_MAX
                ? response.output().substring(0, OUTPUT_PREVIEW_MAX) + "..."
                : response.output();

        ExecutionRecordDocument doc = new ExecutionRecordDocument(
                null,
                response.requestId(),
                lang,
                response.success(),
                preview,
                response.error(),
                response.errorType(),
                response.executionTimeMs(),
                response.executionTimeNanos(),
                response.cancelled(),
                response.isolationMode(),
                response.timestamp() == null ? Instant.now() : response.timestamp()
        );

        historyRepository.save(doc)
                .doOnError(err -> log.warn("Failed to persist execution record: {}", err.getMessage()))
                .subscribe();
    }

    public long getTotalExecutions() { return totalExecutions.sum(); }
    public long getSuccessfulExecutions() { return successfulExecutions.sum(); }
    public long getFailedExecutions() { return failedExecutions.sum(); }

    public double getAverageExecutionTimeMs() {
        long total = totalExecutions.sum();
        return total == 0 ? 0.0 : (double) totalExecutionTimeMs.sum() / total;
    }

    public ConcurrentHashMap<String, LongAdder> getCountByLanguage() { return countByLanguage; }
    public ConcurrentHashMap<String, LongAdder> getSuccessByLanguage() { return successByLanguage; }
    public ConcurrentHashMap<String, LongAdder> getTimeByLanguage() { return timeByLanguage; }
}
