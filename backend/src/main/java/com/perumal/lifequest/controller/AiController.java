package com.perumal.lifequest.controller;

import com.perumal.lifequest.ai.AiGameMasterService;
import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.dto.RpgDtos;
import com.perumal.lifequest.model.AiConversation;
import com.perumal.lifequest.model.AiMessage;
import com.perumal.lifequest.model.Enums;
import com.perumal.lifequest.service.AuditLogService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiGameMasterService aiService;
    private final AuditLogService auditLogService;

    public AiController(AiGameMasterService aiService, AuditLogService auditLogService) {
        this.aiService = aiService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<AiConversation>>> listConversations() {
        return ResponseEntity.ok(ApiResponse.ok(aiService.listConversations(auditLogService.currentUserId())));
    }

    @PostMapping("/conversations")
    public ResponseEntity<ApiResponse<AiConversation>> createConversation(@RequestBody(required = false) Map<String, String> body) {
        String title = body != null ? body.get("title") : null;
        Enums.AiLearningMode mode = Enums.AiLearningMode.GENERAL_GM;
        if (body != null && body.get("learningMode") != null) {
            mode = Enums.AiLearningMode.valueOf(body.get("learningMode"));
        }
        return ResponseEntity.ok(ApiResponse.ok(aiService.createConversation(auditLogService.currentUserId(), title, mode)));
    }

    @GetMapping("/conversations/{id}/messages")
    public ResponseEntity<ApiResponse<List<AiMessage>>> getMessages(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.getMessages(auditLogService.currentUserId(), id)));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(@PathVariable String id) {
        aiService.deleteConversation(auditLogService.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Conversation cleared", null));
    }

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<Map<String, Object>>> chat(@Valid @RequestBody RpgDtos.AiChatRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.chat(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/generate-missions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateMissions(@Valid @RequestBody RpgDtos.AiGenerateMissionsRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.generateMissions(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/analyse-progress")
    public ResponseEntity<ApiResponse<Map<String, Object>>> analyseProgress() {
        return ResponseEntity.ok(ApiResponse.ok(aiService.analyseProgress(auditLogService.currentUserId())));
    }

    @PostMapping("/generate-challenge")
    public ResponseEntity<ApiResponse<Map<String, Object>>> generateChallenge(@Valid @RequestBody RpgDtos.AiChallengeRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.generateChallenge(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/evaluate-answer")
    public ResponseEntity<ApiResponse<Map<String, Object>>> evaluateAnswer(@Valid @RequestBody RpgDtos.AiEvaluateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(aiService.evaluateAnswer(auditLogService.currentUserId(), req)));
    }
}
