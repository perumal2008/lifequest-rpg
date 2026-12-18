package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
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

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("service", "lifequest-backend");
        status.put("timestamp", Instant.now());
        try {
            Document ping = mongoTemplate.executeCommand(new Document("ping", 1));
            Object ok = ping != null ? ping.get("ok") : null;
            boolean isUp = ok instanceof Number number && number.doubleValue() == 1.0;
            status.put("database", isUp ? "UP" : "DEGRADED");
        } catch (Exception ex) {
            status.put("database", "DOWN");
            status.put("databaseError", ex.getMessage());
        }
        return ResponseEntity.ok(ApiResponse.ok("Health check OK", status));
    }
}
