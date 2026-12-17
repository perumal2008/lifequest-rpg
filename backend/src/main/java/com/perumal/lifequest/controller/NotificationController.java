package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.model.NotificationRecord;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public NotificationController(NotificationService notificationService, AuditLogService auditLogService) {
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.listForUser(auditLogService.currentUserId())));
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationRecord>> markRead(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.markRead(auditLogService.currentUserId(), id)));
    }

    @PostMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllRead() {
        notificationService.markAllRead(auditLogService.currentUserId());
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked read", null));
    }

    @PutMapping("/preferences")
    public ResponseEntity<ApiResponse<UserAccount.NotificationPreferences>> updatePrefs(
            @RequestBody UserAccount.NotificationPreferences prefs) {
        return ResponseEntity.ok(ApiResponse.ok("Notification preferences updated",
                notificationService.updatePreferences(auditLogService.currentUserId(), prefs)));
    }
}
