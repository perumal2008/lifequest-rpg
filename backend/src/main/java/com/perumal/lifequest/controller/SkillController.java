package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.SkillTreeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/skills")
public class SkillController {

    private final SkillTreeService skillTreeService;
    private final AuditLogService auditLogService;

    public SkillController(SkillTreeService skillTreeService, AuditLogService auditLogService) {
        this.skillTreeService = skillTreeService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(skillTreeService.getAllSkillsForUser(auditLogService.currentUserId())));
    }

    @GetMapping("/progress")
    public ResponseEntity<ApiResponse<Map<String, Object>>> progress() {
        return ResponseEntity.ok(ApiResponse.ok(skillTreeService.getProgressSummary(auditLogService.currentUserId())));
    }

    @PostMapping("/{code}/unlock")
    public ResponseEntity<ApiResponse<Map<String, Object>>> unlock(@PathVariable String code,
                                                                   @Valid @RequestBody RpgDtos.UnlockSkillRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Skill unlocked via verified evidence",
                skillTreeService.unlockSkill(auditLogService.currentUserId(), code, req)));
    }

    @DeleteMapping("/{code}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteDefaultSkill(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok("Skill removed from your skill tree",
                skillTreeService.deleteDefaultSkill(auditLogService.currentUserId(), code)));
    }

    @DeleteMapping("/trees/{treeCategory}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteDefaultTree(@PathVariable Enums.SkillTreeCategory treeCategory) {
        return ResponseEntity.ok(ApiResponse.ok("Skill tree removed from your account",
                skillTreeService.deleteDefaultTree(auditLogService.currentUserId(), treeCategory)));
    }
}
