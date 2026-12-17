package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.CharacterAttribute;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.service.AttributeService;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.PlayerProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/player")
public class PlayerController {

    private final PlayerProfileService playerProfileService;
    private final AttributeService attributeService;
    private final AuditLogService auditLogService;

    public PlayerController(PlayerProfileService playerProfileService,
                            AttributeService attributeService,
                            AuditLogService auditLogService) {
        this.playerProfileService = playerProfileService;
        this.attributeService = attributeService;
        this.auditLogService = auditLogService;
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
