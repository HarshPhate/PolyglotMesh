package com.polyglotmesh.service;

import com.polyglotmesh.dto.ExecutionHistoryDto;
import com.polyglotmesh.dto.MetricsSummaryDto;
import com.polyglotmesh.metrics.MetricsCollector;
import com.polyglotmesh.repository.ReactiveExecutionHistoryRepository;
import com.polyglotmesh.sandbox.ActiveExecutionRegistry;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Assembles live performance metrics from the in-memory MetricsCollector
 * and execution history from MongoDB.
 */
@Service
public class MetricsService {

    private static final String MEASUREMENT_NOTE =
            "Memory usage and execution time are real JVM measurements. "
            + "Counters reset on restart; full history is persisted in MongoDB.";

    private final MetricsCollector metricsCollector;
    private final ReactiveExecutionHistoryRepository historyRepository;
    private final ActiveExecutionRegistry activeExecutionRegistry;
    private final MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();

    public MetricsService(
            MetricsCollector metricsCollector,
            ReactiveExecutionHistoryRepository historyRepository,
            ActiveExecutionRegistry activeExecutionRegistry) {
        this.metricsCollector = metricsCollector;
        this.historyRepository = historyRepository;
        this.activeExecutionRegistry = activeExecutionRegistry;
    }

    public Mono<MetricsSummaryDto> getSummary(int historyLimit) {
        return historyRepository.findAllByOrderByExecutedAtDesc(PageRequest.of(0, historyLimit))
                .map(doc -> new ExecutionHistoryDto(
                        doc.getId(), doc.getRequestId(), doc.getLanguage(),
                        doc.isSuccess(), doc.getOutputPreview(), doc.getError(),
                        doc.getErrorType(), doc.getExecutionTimeMs(), doc.getExecutionTimeNanos(),
                        doc.isCancelled(), doc.getIsolationMode(), doc.getExecutedAt()))
                .collectList()
                .map(history -> {
                    Map<String, MetricsSummaryDto.LanguageMetricsDto> byLanguage = buildLanguageMetrics();
                    return new MetricsSummaryDto(
                            metricsCollector.getTotalExecutions(),
                            metricsCollector.getSuccessfulExecutions(),
                            metricsCollector.getFailedExecutions(),
                            metricsCollector.getAverageExecutionTimeMs(),
                            byLanguage,
                            memoryMXBean.getHeapMemoryUsage().getUsed(),
                            memoryMXBean.getHeapMemoryUsage().getMax(),
                            memoryMXBean.getNonHeapMemoryUsage().getUsed(),
                            activeExecutionRegistry.activeCount(),
                            history,
                            MEASUREMENT_NOTE
                    );
                });
    }

    private Map<String, MetricsSummaryDto.LanguageMetricsDto> buildLanguageMetrics() {
        ConcurrentHashMap<String, LongAdder> counts = metricsCollector.getCountByLanguage();
        ConcurrentHashMap<String, LongAdder> successes = metricsCollector.getSuccessByLanguage();
        ConcurrentHashMap<String, LongAdder> times = metricsCollector.getTimeByLanguage();

        Map<String, MetricsSummaryDto.LanguageMetricsDto> result = new HashMap<>();
        for (String lang : counts.keySet()) {
            long count = counts.get(lang).sum();
            long success = successes.getOrDefault(lang, new LongAdder()).sum();
            long timeMs = times.getOrDefault(lang, new LongAdder()).sum();
            double avg = count == 0 ? 0.0 : (double) timeMs / count;
            result.put(lang, new MetricsSummaryDto.LanguageMetricsDto(count, success, count - success, avg));
        }
        return result;
    }
}
