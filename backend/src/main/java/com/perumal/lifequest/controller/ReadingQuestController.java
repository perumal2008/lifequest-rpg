package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.ReadingQuest;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.PlayerProfileService;
import com.perumal.lifequest.service.ReadingQuestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reading-quests")
public class ReadingQuestController {

    private final ReadingQuestService readingQuestService;
    private final PlayerProfileService playerProfileService;
    private final AuditLogService auditLogService;

    public ReadingQuestController(ReadingQuestService readingQuestService,
                                  PlayerProfileService playerProfileService,
                                  AuditLogService auditLogService) {
        this.readingQuestService = readingQuestService;
        this.playerProfileService = playerProfileService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list() {
        String userId = auditLogService.currentUserId();
        List<ReadingQuest> quests = readingQuestService.listForUser(userId);
        long completedCount = quests.stream().filter(q -> "COMPLETED".equals(q.getStatus())).count();
        long readingXpEarned = quests.stream()
                .filter(q -> "COMPLETED".equals(q.getStatus()))
                .mapToLong(ReadingQuest::getXpReward)
                .sum();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("quests", quests);
        payload.put("completedCount", completedCount);
        payload.put("totalCount", quests.size());
        payload.put("readingXpEarned", readingXpEarned);
        payload.put("rewardTable", readingQuestService.getRewardTable());
        payload.put("stats", playerProfileService.getStats(userId));
        return ResponseEntity.ok(ApiResponse.ok(payload));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReadingQuest>> createCustom(@RequestBody Map<String, Object> req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Reading quest created",
                        readingQuestService.createCustomQuest(auditLogService.currentUserId(), req)));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ApiResponse<ReadingQuest>> start(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok("Reading started",
                readingQuestService.startReading(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<Map<String, Object>>> complete(@PathVariable String id,
                                                                     @RequestBody(required = false) Map<String, String> body) {
        String note = body != null ? body.get("note") : null;
        return ResponseEntity.ok(ApiResponse.ok("QUEST COMPLETED!",
                readingQuestService.completeQuest(auditLogService.currentUserId(), id, note)));
    }

    @GetMapping("/xp-history")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> xpHistory(
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                readingQuestService.getXpHistoryRows(auditLogService.currentUserId(), size)));
    }

    @PutMapping("/rewards")
    public ResponseEntity<ApiResponse<Map<String, Long>>> updateRewards(@RequestBody Map<String, Long> rewardTable) {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Admin role required to modify global XP reward amounts."));
        }
        return ResponseEntity.ok(ApiResponse.ok("Reward configuration updated",
                readingQuestService.updateRewardTable(auditLogService.currentUserId(), rewardTable)));
    }
}
