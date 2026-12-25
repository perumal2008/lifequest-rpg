package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.SkillTree;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.SkillTreeManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/skill-trees")
public class CustomSkillTreeController {

    private final SkillTreeManagementService managementService;
    private final AuditLogService auditLogService;

    public CustomSkillTreeController(SkillTreeManagementService managementService, AuditLogService auditLogService) {
        this.managementService = managementService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list(
            @RequestParam(defaultValue = "true") boolean includeArchived) {
        return ResponseEntity.ok(ApiResponse.ok(
                managementService.listForUser(auditLogService.currentUserId(), includeArchived)));
    }

    @PostMapping("/generate-preview")
    public ResponseEntity<ApiResponse<SkillTree>> generatePreview(@RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Skill tree preview generated",
                managementService.generatePreview(auditLogService.currentUserId(), req)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SkillTree>> create(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Skill tree created",
                        managementService.createTree(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/import-predefined/{category}")
    public ResponseEntity<ApiResponse<SkillTree>> importPredefined(@PathVariable String category) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Imported standard skill tree for customization",
                        managementService.importPredefinedTree(auditLogService.currentUserId(), category)));
    }

    @GetMapping("/{treeId}")
    public ResponseEntity<ApiResponse<SkillTree>> getOne(@PathVariable String treeId) {
        return ResponseEntity.ok(ApiResponse.ok(
                managementService.getTree(auditLogService.currentUserId(), treeId)));
    }

    @PutMapping("/{treeId}")
    public ResponseEntity<ApiResponse<SkillTree>> update(@PathVariable String treeId, @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Skill tree updated",
                managementService.updateTree(auditLogService.currentUserId(), treeId, req)));
    }

    @PostMapping("/{treeId}/regenerate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> regenerate(
            @PathVariable String treeId,
            @RequestBody(required = false) Map<String, Object> req) {
        boolean apply = req != null && Boolean.TRUE.equals(req.get("apply"));
        return ResponseEntity.ok(ApiResponse.ok(
                apply ? "Skill tree regenerated cleanly" : "Preview generated preserving completed & manual nodes",
                managementService.regenerateTree(auditLogService.currentUserId(), treeId, apply)));
    }

    @PostMapping("/{treeId}/branches")
    public ResponseEntity<ApiResponse<SkillTree>> addBranch(@PathVariable String treeId, @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Branch added",
                managementService.addBranch(auditLogService.currentUserId(), treeId, req)));
    }

    @DeleteMapping("/{treeId}/branches/{branchId}")
    public ResponseEntity<ApiResponse<SkillTree>> deleteBranch(@PathVariable String treeId, @PathVariable String branchId) {
        return ResponseEntity.ok(ApiResponse.ok("Branch removed",
                managementService.deleteBranch(auditLogService.currentUserId(), treeId, branchId)));
    }

    @PostMapping("/{treeId}/branches/{branchId}/regenerate")
    public ResponseEntity<ApiResponse<SkillTree>> regenerateBranch(
            @PathVariable String treeId,
            @PathVariable String branchId,
            @RequestBody(required = false) Map<String, Object> req) {
        String hint = req != null && req.get("hint") != null ? req.get("hint").toString() : "";
        return ResponseEntity.ok(ApiResponse.ok("Branch regenerated",
                managementService.regenerateBranch(auditLogService.currentUserId(), treeId, branchId, hint)));
    }

    @PostMapping("/{treeId}/nodes")
    public ResponseEntity<ApiResponse<SkillTree>> addNode(@PathVariable String treeId, @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Skill node added",
                managementService.addNode(auditLogService.currentUserId(), treeId, req)));
    }

    @PutMapping("/{treeId}/nodes/{nodeId}")
    public ResponseEntity<ApiResponse<SkillTree>> updateNode(
            @PathVariable String treeId, @PathVariable String nodeId, @RequestBody Map<String, Object> req) {
        return ResponseEntity.ok(ApiResponse.ok("Skill node updated",
                managementService.updateNode(auditLogService.currentUserId(), treeId, nodeId, req)));
    }

    @DeleteMapping("/{treeId}/nodes/{nodeId}")
    public ResponseEntity<ApiResponse<SkillTree>> deleteNode(@PathVariable String treeId, @PathVariable String nodeId) {
        return ResponseEntity.ok(ApiResponse.ok("Skill node deleted",
                managementService.deleteNode(auditLogService.currentUserId(), treeId, nodeId)));
    }

    @PostMapping("/{treeId}/nodes/{nodeId}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> completeNode(
            @PathVariable String treeId, @PathVariable String nodeId, @RequestBody Map<String, Object> req) {
        String evidence = req != null && req.get("evidence") != null ? req.get("evidence").toString() : "";
        boolean mastered = req != null && Boolean.TRUE.equals(req.get("mastered"));
        return ResponseEntity.ok(ApiResponse.ok("Skill node completed with verified evidence!",
                managementService.completeNode(auditLogService.currentUserId(), treeId, nodeId, evidence, mastered)));
    }

    @PostMapping("/{treeId}/nodes/{nodeId}/add-to-quests")
    public ResponseEntity<ApiResponse<Map<String, Object>>> addNodeToQuests(
            @PathVariable String treeId, @PathVariable String nodeId, @RequestBody(required = false) Map<String, Object> req) {
        String questType = req != null && req.get("questType") != null ? req.get("questType").toString() : "PRACTICE";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Skill quest added to Quest Board",
                        managementService.addNodeToQuests(auditLogService.currentUserId(), treeId, nodeId, questType)));
    }

    @PostMapping("/{treeId}/archive")
    public ResponseEntity<ApiResponse<SkillTree>> archive(@PathVariable String treeId) {
        return ResponseEntity.ok(ApiResponse.ok("Skill tree archived",
                managementService.archiveTree(auditLogService.currentUserId(), treeId)));
    }

    @PostMapping("/{treeId}/restore")
    public ResponseEntity<ApiResponse<SkillTree>> restore(@PathVariable String treeId) {
        return ResponseEntity.ok(ApiResponse.ok("Skill tree restored",
                managementService.restoreTree(auditLogService.currentUserId(), treeId)));
    }

    @DeleteMapping("/{treeId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> delete(
            @PathVariable String treeId,
            @RequestParam(defaultValue = "false") boolean confirmed) {
        return ResponseEntity.ok(ApiResponse.ok(
                confirmed ? "Skill tree permanently deleted (historical XP preserved)" : "Confirm permanent deletion",
                managementService.deleteTreePermanently(auditLogService.currentUserId(), treeId, confirmed)));
    }
}
