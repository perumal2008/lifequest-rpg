package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final MongoTemplate mongoTemplate;

    public HealthController(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @GetMapping("/live")
    public ResponseEntity<ApiResponse<Map<String, Object>>> live() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("status", "LIVE");
        status.put("service", "lifequest-backend");
        status.put("timestamp", Instant.now());
        return ResponseEntity.ok(ApiResponse.ok("Backend process live", status));
    }

    @GetMapping("/ready")
    public ResponseEntity<ApiResponse<Map<String, Object>>> ready() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("service", "lifequest-backend");
        status.put("timestamp", Instant.now());
        long startNs = System.nanoTime();
        try {
            Document ping = mongoTemplate.executeCommand(new Document("ping", 1));
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            Object ok = ping != null ? ping.get("ok") : null;
            boolean isUp = ok instanceof Number number && number.doubleValue() == 1.0;
            status.put("database", isUp ? "UP" : "DEGRADED");
            status.put("dbLatencyMs", latencyMs);
            if (!isUp) {
                status.put("status", "DEGRADED");
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                        .body(ApiResponse.ok("Database degraded", status));
            }
            status.put("status", "READY");
            return ResponseEntity.ok(ApiResponse.ok("Backend ready", status));
        } catch (Exception ex) {
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            status.put("status", "UNAVAILABLE");
            status.put("database", "DOWN");
            status.put("dbLatencyMs", latencyMs);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.ok("Database unavailable", status));
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("service", "lifequest-backend");
        status.put("timestamp", Instant.now());
        long startNs = System.nanoTime();
        try {
            Document ping = mongoTemplate.executeCommand(new Document("ping", 1));
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            Object ok = ping != null ? ping.get("ok") : null;
            boolean isUp = ok instanceof Number number && number.doubleValue() == 1.0;
            status.put("database", isUp ? "UP" : "DEGRADED");
            status.put("dbLatencyMs", latencyMs);
        } catch (Exception ex) {
            status.put("database", "DOWN");
            status.put("databaseError", ex.getMessage());
        }
        return ResponseEntity.ok(ApiResponse.ok("Health check OK", status));
    }
}
