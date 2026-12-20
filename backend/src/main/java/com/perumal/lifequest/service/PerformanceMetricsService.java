package com.perumal.lifequest.service;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Bounded in-memory API performance metrics (NO passwords, tokens, or PII stored).
 */
@Service
public class PerformanceMetricsService {

    private final ConcurrentHashMap<String, EndpointBucket> buckets = new ConcurrentHashMap<>();
    private volatile long startupDurationMs = -1L;

    private static final class EndpointBucket {
        final LongAdder count = new LongAdder();
        final LongAdder totalMs = new LongAdder();
        final LongAdder errors = new LongAdder();
        final AtomicLong maxMs = new AtomicLong(0L);
        volatile int lastStatus = 200;

        void record(long durationMs, int status) {
            count.increment();
            totalMs.add(durationMs);
            if (status >= 400) errors.increment();
            maxMs.accumulateAndGet(durationMs, Math::max);
            lastStatus = status;
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        startupDurationMs = ManagementFactory.getRuntimeMXBean().getUptime();
    }

    public void recordRequest(String method, String routePattern, long durationMs, int status) {
        if (buckets.size() > 150) return; // bounded memory guard
        String key = method + " " + normalizePath(routePattern);
        buckets.computeIfAbsent(key, k -> new EndpointBucket()).record(durationMs, status);
    }

    public Map<String, Object> buildReport() {
        long totalRequests = 0L;
        long totalDuration = 0L;
        long totalErrors = 0L;

        List<Map<String, Object>> endpoints = buckets.entrySet().stream()
                .map(entry -> {
                    EndpointBucket b = entry.getValue();
                    long c = b.count.sum();
                    long t = b.totalMs.sum();
                    long e = b.errors.sum();
                    double avg = c > 0 ? Math.round((t * 10.0) / c) / 10.0 : 0.0;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("endpoint", entry.getKey());
                    row.put("requests", c);
                    row.put("avgMs", avg);
                    row.put("maxMs", b.maxMs.get());
                    row.put("errors", e);
                    row.put("lastStatus", b.lastStatus);
                    return row;
                })
                .sorted(Comparator.comparingDouble((Map<String, Object> r) -> (Double) r.get("avgMs")).reversed())
                .toList();

        for (EndpointBucket b : buckets.values()) {
            totalRequests += b.count.sum();
            totalDuration += b.totalMs.sum();
            totalErrors += b.errors.sum();
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("startupDurationMs", startupDurationMs);
        report.put("totalRequests", totalRequests);
        report.put("overallAvgMs", totalRequests > 0 ? Math.round((totalDuration * 10.0) / totalRequests) / 10.0 : 0.0);
        report.put("errorRatePercent", totalRequests > 0 ? Math.round((totalErrors * 1000.0) / totalRequests) / 10.0 : 0.0);
        report.put("slowestEndpoints", endpoints.stream().limit(10).toList());
        report.put("endpoints", endpoints);
        return report;
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) return "/";
        // Collapse Mongo ObjectIds & UUIDs so bucket keys remain bounded and PII-free
        return path
                .replaceAll("/[0-9a-fA-F]{24}(?=/|$)", "/{id}")
                .replaceAll("/[0-9a-fA-F\\-]{36}(?=/|$)", "/{uuid}");
    }
}
