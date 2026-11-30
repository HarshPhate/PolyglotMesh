package com.polyglotmesh.controller;

import com.polyglotmesh.dto.MetricsSummaryDto;
import com.polyglotmesh.service.MetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/metrics")
public class MetricsController {

    private final MetricsService metricsService;

    public MetricsController(MetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @GetMapping
    public Mono<MetricsSummaryDto> metrics(
            @RequestParam(defaultValue = "20") int historyLimit) {
        return metricsService.getSummary(Math.min(historyLimit, 100));
    }
}
