package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.service.AttributeService;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.PlayerProfileService;
import com.perumal.lifequest.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/player")
public class PlayerController {

    private final PlayerProfileService playerProfileService;
    private final AttributeService attributeService;
    private final ScheduleService scheduleService;
    private final AuditLogService auditLogService;

    public PlayerController(PlayerProfileService playerProfileService,
                            AttributeService attributeService,
                            ScheduleService scheduleService,
                            AuditLogService auditLogService) {
        this.playerProfileService = playerProfileService;
        this.attributeService = attributeService;
        this.scheduleService = scheduleService;
        this.auditLogService = auditLogService;
    }

    /** Single-round-trip critical dashboard bootstrap (Stage 1 + today's timetable). */
    @GetMapping("/dashboard-bootstrap")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardBootstrap() {
        String userId = auditLogService.currentUserId();
        Map<String, Object> stats = playerProfileService.getStats(userId);
        Map<String, Object> profileView = playerProfileService.getProfileView(userId);
        Map<String, Object> schedule = scheduleService.getScheduleView(userId, null, null, stats);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("stats", stats);
        payload.put("profileView", profileView);
        payload.put("schedule", schedule);
        return ResponseEntity.ok(ApiResponse.ok(payload));
    }

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProfile() {
        return ResponseEntity.ok(ApiResponse.ok(playerProfileService.getProfileView(auditLogService.currentUserId())));
    }

    @PutMapping("/profile")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateProfile(@Valid @RequestBody RpgDtos.ProfileUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated",
                playerProfileService.updateOrOnboard(auditLogService.currentUserId(), req, false)));
    }

    @PostMapping("/onboarding")
    public ResponseEntity<ApiResponse<Map<String, Object>>> completeOnboarding(@Valid @RequestBody RpgDtos.ProfileUpdateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Onboarding initialized",
                playerProfileService.updateOrOnboard(auditLogService.currentUserId(), req, true)));
    }

    @PostMapping("/claims/{claimId}/confirm")
    public ResponseEntity<ApiResponse<Map<String, Object>>> confirmClaim(@PathVariable String claimId,
                                                                         @Valid @RequestBody RpgDtos.ConfirmClaimRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Achievement verified",
                playerProfileService.confirmReportedAchievement(auditLogService.currentUserId(), claimId, req)));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStats() {
        return ResponseEntity.ok(ApiResponse.ok(playerProfileService.getStats(auditLogService.currentUserId())));
    }

    @GetMapping("/attributes")
    public ResponseEntity<ApiResponse<List<CharacterAttribute>>> getAttributes() {
        return ResponseEntity.ok(ApiResponse.ok(attributeService.getAllForUser(auditLogService.currentUserId())));
    }

    @GetMapping("/attributes/deleted")
    public ResponseEntity<ApiResponse<List<CharacterAttribute>>> getDeletedAttributes() {
        return ResponseEntity.ok(ApiResponse.ok(attributeService.getDeletedForUser(auditLogService.currentUserId())));
    }

    @GetMapping("/attributes/{key}/detail")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAttributeDetail(@PathVariable Enums.AttributeKey key) {
        return ResponseEntity.ok(ApiResponse.ok(attributeService.getAttributeDetail(auditLogService.currentUserId(), key)));
    }

    @DeleteMapping("/attributes/{key}")
    public ResponseEntity<ApiResponse<CharacterAttribute>> deleteAttribute(@PathVariable Enums.AttributeKey key) {
        return ResponseEntity.ok(ApiResponse.ok("Attribute removed from active list",
                attributeService.deleteAttribute(auditLogService.currentUserId(), key)));
    }

    @PostMapping("/attributes/restore")
    public ResponseEntity<ApiResponse<CharacterAttribute>> restoreAttribute(@RequestBody Map<String, String> body) {
        String rawKey = body != null ? body.get("attributeKey") : null;
        return ResponseEntity.ok(ApiResponse.ok("Attribute restored",
                attributeService.restoreAttribute(auditLogService.currentUserId(), rawKey)));
    }

    @PostMapping("/attributes/{key}/assess")
    public ResponseEntity<ApiResponse<CharacterAttribute>> assessAttribute(@PathVariable Enums.AttributeKey key,
                                                                           @Valid @RequestBody RpgDtos.AttributeAssessmentRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Attribute assessed with evidence",
                attributeService.assessAttribute(auditLogService.currentUserId(), key, req)));
    }

    @PostMapping("/attributes/{key}/approve-ai")
    public ResponseEntity<ApiResponse<CharacterAttribute>> approveAi(@PathVariable Enums.AttributeKey key,
                                                                     @Valid @RequestBody RpgDtos.ApproveAiAttributeRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("AI attribute recommendation verified",
                attributeService.approveAiRecommendation(auditLogService.currentUserId(), key, req)));
    }
}
