package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.AuditLog;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.PrivacyExportService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/privacy")
public class PrivacyController {

    private final PrivacyExportService privacyExportService;
    private final AuditLogService auditLogService;

    public PrivacyController(PrivacyExportService privacyExportService, AuditLogService auditLogService) {
        this.privacyExportService = privacyExportService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/export")
    public ResponseEntity<ApiResponse<Map<String, Object>>> exportAll() {
        return ResponseEntity.ok(ApiResponse.ok("Personal archive exported",
                privacyExportService.exportUserData(auditLogService.currentUserId())));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<Page<AuditLog>>> auditLogs(@RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                privacyExportService.getAuditLogs(auditLogService.currentUserId(), page, Math.min(100, size))));
    }
}
