package com.polyglotmesh.execution;

import com.polyglotmesh.dto.ExecutionRequest;
import com.polyglotmesh.dto.ExecutionResponse;
import com.polyglotmesh.metrics.MetricsCollector;
import com.polyglotmesh.model.IsolationMode;
import com.polyglotmesh.model.SupportedLanguage;
import com.polyglotmesh.service.ExecutionService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * AOP aspect that transparently records every execution result into MetricsCollector
 * without polluting ExecutionService with cross-cutting concerns.
 */
@Aspect
@Component
public class ExecutionMetricsAspect {

    private final MetricsCollector metricsCollector;

    public ExecutionMetricsAspect(MetricsCollector metricsCollector) {
        this.metricsCollector = metricsCollector;
    }

    @SuppressWarnings("unchecked")
    @Around("execution(* com.polyglotmesh.service.ExecutionService.execute(..))")
    public Object recordMetrics(ProceedingJoinPoint pjp) throws Throwable {
        Object result = pjp.proceed();
        if (result instanceof Mono<?> mono) {
            return ((Mono<ExecutionResponse>) mono).doOnNext(metricsCollector::record);
        }
        return result;
    }
}
