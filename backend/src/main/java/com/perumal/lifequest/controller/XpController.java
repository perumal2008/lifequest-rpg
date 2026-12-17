package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.XpTransaction;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.XpLedgerService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/xp")
public class XpController {

    private final XpLedgerService xpLedgerService;
    private final AuditLogService auditLogService;

    public XpController(XpLedgerService xpLedgerService, AuditLogService auditLogService) {
        this.xpLedgerService = xpLedgerService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<Page<XpTransaction>>> history(@RequestParam(defaultValue = "0") int page,
                                                                    @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                xpLedgerService.getHistory(auditLogService.currentUserId(), page, Math.min(100, size))));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> summary() {
        return ResponseEntity.ok(ApiResponse.ok(xpLedgerService.getSummary(auditLogService.currentUserId())));
    }
}
