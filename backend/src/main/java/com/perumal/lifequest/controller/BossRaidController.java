package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.BossRaid;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.BossRaidService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/boss-raids")
public class BossRaidController {

    private final BossRaidService bossRaidService;
    private final AuditLogService auditLogService;

    public BossRaidController(BossRaidService bossRaidService, AuditLogService auditLogService) {
        this.bossRaidService = bossRaidService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(
            @RequestParam(required = false) String cadence) {
        return ResponseEntity.ok(ApiResponse.ok(
                bossRaidService.getDashboard(auditLogService.currentUserId(), cadence)));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<ApiResponse<BossRaid>> acceptRaid(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Boss raid accepted! Complete verified objectives to reduce HP.",
                bossRaidService.acceptRaid(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/{id}/objectives/{objectiveKey}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> completeObjective(
            @PathVariable String id,
            @PathVariable String objectiveKey,
            @RequestBody(required = false) Map<String, Object> req) {
        String evidence = req != null && req.get("evidence") != null ? req.get("evidence").toString() : "";
        Map<String, Object> res = bossRaidService.completeObjective(
                auditLogService.currentUserId(), id, objectiveKey, evidence);
        boolean defeated = Boolean.TRUE.equals(res.get("bossDefeated"));
        String msg = defeated
                ? "BOSS DEFEATED! Verified XP awarded."
                : "Critical hit! -" + res.get("damageDealt") + " HP dealt.";
        return ResponseEntity.ok(ApiResponse.ok(msg, res));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<Page<BossRaid>>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                bossRaidService.getHistory(auditLogService.currentUserId(), page, size)));
    }
}
