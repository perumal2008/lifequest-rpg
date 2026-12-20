package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.service.PerformanceMetricsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/internal/perf")
public class PerfController {

    private final PerformanceMetricsService metricsService;

    public PerfController(PerformanceMetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getReport() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Developer/admin access required for performance metrics."));
        }
        return ResponseEntity.ok(ApiResponse.ok(metricsService.buildReport()));
    }
}
