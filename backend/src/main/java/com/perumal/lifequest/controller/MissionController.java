package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.model.Mission;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.MissionEngineService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/missions")
public class MissionController {

    private final MissionEngineService missionEngineService;
    private final AuditLogService auditLogService;

    public MissionController(MissionEngineService missionEngineService, AuditLogService auditLogService) {
        this.missionEngineService = missionEngineService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Mission>>> list(@RequestParam(required = false) Enums.MissionCategory category,
                                                           @RequestParam(required = false) Enums.MissionStatus status,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                missionEngineService.listMissions(auditLogService.currentUserId(), category, status, page, Math.min(100, size))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Mission>> create(@Valid @RequestBody RpgDtos.CreateMissionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Mission created",
                        missionEngineService.createMission(auditLogService.currentUserId(), req, false, null, null)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Mission>> getOne(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(missionEngineService.getMission(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<Mission>> activate(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Mission activated",
                missionEngineService.activateMission(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> complete(@PathVariable String id,
                                                                     @Valid @RequestBody RpgDtos.CompleteMissionRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Mission verified and XP recorded",
                missionEngineService.completeMission(auditLogService.currentUserId(), id, req)));
    }

    @PostMapping("/{id}/postpone")
    public ResponseEntity<ApiResponse<Mission>> postpone(@PathVariable String id,
                                                         @RequestBody(required = false) RpgDtos.PostponeMissionRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Mission postponed",
                missionEngineService.postponeMission(auditLogService.currentUserId(), id, req)));
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<ApiResponse<Mission>> resume(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Mission resumed",
                missionEngineService.resumeMission(auditLogService.currentUserId(), id)));
    }

    @GetMapping("/preferences")
    public ResponseEntity<ApiResponse<Map<String, Object>>> preferences() {
        return ResponseEntity.ok(ApiResponse.ok(
                missionEngineService.getQuestPreferences(auditLogService.currentUserId())));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<Map<String, Object>>> savePreferences(
            @Valid @RequestBody RpgDtos.QuestPreferencesRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Quest category preferences saved",
                missionEngineService.saveQuestPreferences(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/generate-selected")
    public ResponseEntity<ApiResponse<java.util.List<Mission>>> generateSelected() {
        return ResponseEntity.ok(ApiResponse.ok("Skill-linked quests generated",
                missionEngineService.generateSelectedQuests(auditLogService.currentUserId())));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Mission>> cancel(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Mission cancelled",
                missionEngineService.cancelMission(auditLogService.currentUserId(), id)));
    }
}
