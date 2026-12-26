package com.perumal.lifequest.controller;

import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.SkillIntelligenceService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/skill-intelligence")
public class SkillIntelligenceController {

    private final SkillIntelligenceService intelligenceService;
    private final AuditLogService auditLogService;

    public SkillIntelligenceController(SkillIntelligenceService intelligenceService,
                                       AuditLogService auditLogService) {
        this.intelligenceService = intelligenceService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/standard/{code}")
    public Map<String, Object> getStandard(@PathVariable String code) {
        return intelligenceService.getStandardSkillIntelligence(auditLogService.currentUserId(), code);
    }

    @GetMapping("/custom/{treeId}/{nodeId}")
    public Map<String, Object> getCustom(@PathVariable String treeId,
                                         @PathVariable String nodeId) {
        return intelligenceService.getCustomNodeIntelligence(auditLogService.currentUserId(), treeId, nodeId);
    }

    @PostMapping("/standard/{code}/start")
    public Map<String, Object> startStandard(@PathVariable String code) {
        return intelligenceService.startLearning(auditLogService.currentUserId(), "STANDARD", null, code);
    }

    @PostMapping("/custom/{treeId}/{nodeId}/start")
    public Map<String, Object> startCustom(@PathVariable String treeId,
                                           @PathVariable String nodeId) {
        return intelligenceService.startLearning(auditLogService.currentUserId(), "CUSTOM", treeId, nodeId);
    }

    @PostMapping("/standard/{code}/lessons/{lessonId}/complete")
    public Map<String, Object> completeStandardLesson(@PathVariable String code,
                                                      @PathVariable String lessonId,
                                                      @RequestBody(required = false) Map<String, Object> body) {
        int minutes = body != null && body.get("minutesSpent") instanceof Number n ? n.intValue() : 15;
        return intelligenceService.completeLesson(auditLogService.currentUserId(), "STANDARD", null, code, lessonId, minutes);
    }

    @PostMapping("/custom/{treeId}/{nodeId}/lessons/{lessonId}/complete")
    public Map<String, Object> completeCustomLesson(@PathVariable String treeId,
                                                    @PathVariable String nodeId,
                                                    @PathVariable String lessonId,
                                                    @RequestBody(required = false) Map<String, Object> body) {
        int minutes = body != null && body.get("minutesSpent") instanceof Number n ? n.intValue() : 15;
        return intelligenceService.completeLesson(auditLogService.currentUserId(), "CUSTOM", treeId, nodeId, lessonId, minutes);
    }

    @PostMapping("/standard/{code}/resources/{index}/toggle")
    public Map<String, Object> toggleStandardResource(@PathVariable String code,
                                                      @PathVariable int index) {
        return intelligenceService.toggleResource(auditLogService.currentUserId(), "STANDARD", null, code, index);
    }

    @PostMapping("/custom/{treeId}/{nodeId}/resources/{index}/toggle")
    public Map<String, Object> toggleCustomResource(@PathVariable String treeId,
                                                    @PathVariable String nodeId,
                                                    @PathVariable int index) {
        return intelligenceService.toggleResource(auditLogService.currentUserId(), "CUSTOM", treeId, nodeId, index);
    }

    @PostMapping("/standard/{code}/practice")
    public Map<String, Object> practiceStandard(@PathVariable String code,
                                                @RequestBody Map<String, String> body) {
        return intelligenceService.submitPractice(auditLogService.currentUserId(), "STANDARD", null, code, body.get("notes"));
    }

    @PostMapping("/custom/{treeId}/{nodeId}/practice")
    public Map<String, Object> practiceCustom(@PathVariable String treeId,
                                              @PathVariable String nodeId,
                                              @RequestBody Map<String, String> body) {
        return intelligenceService.submitPractice(auditLogService.currentUserId(), "CUSTOM", treeId, nodeId, body.get("notes"));
    }

    @PostMapping("/standard/{code}/quiz")
    public Map<String, Object> quizStandard(@PathVariable String code,
                                            @RequestBody Map<String, Map<String, Integer>> body) {
        return intelligenceService.submitQuiz(auditLogService.currentUserId(), "STANDARD", null, code, body.get("answers"));
    }

    @PostMapping("/custom/{treeId}/{nodeId}/quiz")
    public Map<String, Object> quizCustom(@PathVariable String treeId,
                                          @PathVariable String nodeId,
                                          @RequestBody Map<String, Map<String, Integer>> body) {
        return intelligenceService.submitQuiz(auditLogService.currentUserId(), "CUSTOM", treeId, nodeId, body.get("answers"));
    }

    @PostMapping("/standard/{code}/master")
    public Map<String, Object> masterStandard(@PathVariable String code,
                                              @RequestBody Map<String, String> body) {
        return intelligenceService.masterSkill(auditLogService.currentUserId(), "STANDARD", null, code, body.get("evidence"));
    }

    @PostMapping("/custom/{treeId}/{nodeId}/master")
    public Map<String, Object> masterCustom(@PathVariable String treeId,
                                            @PathVariable String nodeId,
                                            @RequestBody Map<String, String> body) {
        return intelligenceService.masterSkill(auditLogService.currentUserId(), "CUSTOM", treeId, nodeId, body.get("evidence"));
    }
}
