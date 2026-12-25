package com.perumal.lifequest.controller;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.model.NotificationRecord;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.service.AuditLogService;
import com.perumal.lifequest.service.NotificationService;
import com.perumal.lifequest.service.WebPushService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final WebPushService webPushService;
    private final AuditLogService auditLogService;
    private final ConcurrentHashMap<String, Deque<Long>> testRateWindow = new ConcurrentHashMap<>();

    public NotificationController(NotificationService notificationService,
                                  WebPushService webPushService,
                                  AuditLogService auditLogService) {
        this.notificationService = notificationService;
        this.webPushService = webPushService;
        this.auditLogService = auditLogService;
    }

    public static class SubscribeRequest {
        @NotBlank
        private String endpoint;
        @NotNull
        private Keys keys;
        private String deviceLabel;
        private String browser;

        public static class Keys {
            @NotBlank
            private String p256dh;
            @NotBlank
            private String auth;

            public String getP256dh() { return p256dh; }
            public void setP256dh(String p256dh) { this.p256dh = p256dh; }
            public String getAuth() { return auth; }
            public void setAuth(String auth) { this.auth = auth; }
        }

        public String getEndpoint() { return endpoint; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public Keys getKeys() { return keys; }
        public void setKeys(Keys keys) { this.keys = keys; }
        public String getDeviceLabel() { return deviceLabel; }
        public void setDeviceLabel(String deviceLabel) { this.deviceLabel = deviceLabel; }
        public String getBrowser() { return browser; }
        public void setBrowser(String browser) { this.browser = browser; }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> list() {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.listForUser(auditLogService.currentUserId())));
    }

    @GetMapping("/history")
    public ResponseEntity<ApiResponse<Map<String, Object>>> history() {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.listForUser(auditLogService.currentUserId())));
    }

    @GetMapping("/vapid-public-key")
    public ResponseEntity<ApiResponse<Map<String, Object>>> vapidPublicKey() {
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "configured", webPushService.isConfigured(),
                "publicKey", webPushService.getPublicKey()
        )));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> status() {
        return ResponseEntity.ok(ApiResponse.ok(webPushService.getStatus(auditLogService.currentUserId())));
    }

    @PostMapping("/subscribe")
    public ResponseEntity<ApiResponse<Map<String, Object>>> subscribe(@Valid @RequestBody SubscribeRequest req) {
        String userId = auditLogService.currentUserId();
        Map<String, Object> result = webPushService.subscribe(
                userId,
                req.getEndpoint(),
                req.getKeys().getP256dh(),
                req.getKeys().getAuth(),
                req.getDeviceLabel(),
                req.getBrowser()
        );
        return ResponseEntity.ok(ApiResponse.ok("Push subscription registered", result));
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<ApiResponse<Map<String, Object>>> unsubscribe(@RequestBody(required = false) Map<String, String> body) {
        String userId = auditLogService.currentUserId();
        String endpoint = body != null ? body.get("endpoint") : null;
        return ResponseEntity.ok(ApiResponse.ok("Push subscription updated", webPushService.unsubscribe(userId, endpoint)));
    }

    @PostMapping("/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendTest(@RequestBody(required = false) Map<String, String> body) {
        String userId = auditLogService.currentUserId();
        enforceTestRateLimit(userId);
        String title = body != null && body.get("title") != null ? body.get("title") : "LIFEQUEST SYSTEM";
        String message = body != null && body.get("body") != null
                ? body.get("body")
                : "Test push delivery verified from LIFEQUEST server, Hunter!";
        Map<String, Object> result = webPushService.sendToUser(
                userId,
                title,
                message,
                "/notifications",
                "TEST",
                null,
                true
        );
        return ResponseEntity.ok(ApiResponse.ok("Test push processed", result));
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

    @PatchMapping("/preferences")
    public ResponseEntity<ApiResponse<UserAccount.NotificationPreferences>> patchPrefs(
            @RequestBody Map<String, Object> patch) {
        return ResponseEntity.ok(ApiResponse.ok("Notification preferences patched",
                notificationService.patchPreferences(auditLogService.currentUserId(), patch)));
    }

    private void enforceTestRateLimit(String userId) {
        long nowMs = Instant.now().toEpochMilli();
        Deque<Long> window = testRateWindow.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && nowMs - window.peekFirst() > 60_000L) {
                window.pollFirst();
            }
            if (window.size() >= 6) {
                throw new BusinessException(HttpStatus.TOO_MANY_REQUESTS,
                        "Too many test notifications sent. Please wait a minute before retrying.");
            }
            window.addLast(nowMs);
        }
    }
}
