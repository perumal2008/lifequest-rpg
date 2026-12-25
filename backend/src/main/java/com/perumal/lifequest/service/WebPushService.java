package com.perumal.lifequest.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.common.BusinessException;
import com.perumal.lifequest.config.AppProperties;
import com.perumal.lifequest.model.PushDeliveryLog;
import com.perumal.lifequest.model.PushSubscriptionRecord;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.PushDeliveryLogRepository;
import com.perumal.lifequest.repository.PushSubscriptionRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import jakarta.annotation.PostConstruct;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.Security;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

@Service
public class WebPushService {

    private static final Logger log = LoggerFactory.getLogger(WebPushService.class);

    private final AppProperties appProperties;
    private final PushSubscriptionRepository subscriptionRepository;
    private final PushDeliveryLogRepository deliveryLogRepository;
    private final UserAccountRepository userAccountRepository;
    private final ObjectMapper objectMapper;

    private volatile PushService pushService;

    public WebPushService(AppProperties appProperties,
                          PushSubscriptionRepository subscriptionRepository,
                          PushDeliveryLogRepository deliveryLogRepository,
                          UserAccountRepository userAccountRepository,
                          ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.subscriptionRepository = subscriptionRepository;
        this.deliveryLogRepository = deliveryLogRepository;
        this.userAccountRepository = userAccountRepository;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        rebuildClient();
    }

    public synchronized void rebuildClient() {
        AppProperties.WebPush cfg = appProperties.getWebpush();
        if (cfg == null || !cfg.isEnabled() || isBlank(cfg.getPublicKey()) || isBlank(cfg.getPrivateKey())) {
            this.pushService = null;
            return;
        }
        try {
            PushService service = new PushService();
            service.setPublicKey(cfg.getPublicKey().trim());
            service.setPrivateKey(cfg.getPrivateKey().trim());
            service.setSubject(isBlank(cfg.getSubject()) ? "mailto:notifications@lifequest-rpg.app" : cfg.getSubject().trim());
            this.pushService = service;
        } catch (Exception ex) {
            log.warn("WebPush client initialization failed: {}", ex.getMessage());
            this.pushService = null;
        }
    }

    public boolean isConfigured() {
        return pushService != null;
    }

    public String getPublicKey() {
        AppProperties.WebPush cfg = appProperties.getWebpush();
        return cfg != null && cfg.getPublicKey() != null ? cfg.getPublicKey().trim() : "";
    }

    public Map<String, Object> subscribe(String userId, String endpoint, String p256dh, String auth,
                                         String deviceLabel, String browser) {
        if (isBlank(endpoint) || (!endpoint.startsWith("https://") && !endpoint.startsWith("http://localhost"))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Valid HTTPS push endpoint is required.");
        }
        if (isBlank(p256dh) || isBlank(auth)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Push encryption keys (p256dh and auth) are required.");
        }

        Instant now = Instant.now();
        PushSubscriptionRecord record = subscriptionRepository.findByUserIdAndEndpoint(userId, endpoint.trim())
                .orElseGet(PushSubscriptionRecord::new);

        boolean isNew = record.getId() == null;
        if (isNew) {
            record.setUserId(userId);
            record.setEndpoint(endpoint.trim());
            record.setCreatedAt(now);
        }
        record.setP256dh(p256dh.trim());
        record.setAuth(auth.trim());
        record.setDeviceLabel(isBlank(deviceLabel) ? "Browser Device" : deviceLabel.trim());
        record.setBrowser(isBlank(browser) ? "Unknown Browser" : browser.trim());
        record.setActive(true);
        record.setLastFailureReason(null);
        record.setUpdatedAt(now);

        PushSubscriptionRecord saved = subscriptionRepository.save(record);

        userAccountRepository.findById(userId).ifPresent(user -> {
            if (user.getNotificationPreferences() != null && !user.getNotificationPreferences().isPermissionGranted()) {
                user.getNotificationPreferences().setPermissionGranted(true);
                user.setUpdatedAt(now);
                userAccountRepository.save(user);
            }
        });

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("subscriptionId", saved.getId());
        res.put("deviceLabel", saved.getDeviceLabel());
        res.put("browser", saved.getBrowser());
        res.put("active", saved.isActive());
        res.put("created", isNew);
        res.put("updatedAt", saved.getUpdatedAt());
        return res;
    }

    public Map<String, Object> unsubscribe(String userId, String endpoint) {
        Instant now = Instant.now();
        int deactivated = 0;
        if (!isBlank(endpoint)) {
            Optional<PushSubscriptionRecord> match = subscriptionRepository.findByUserIdAndEndpoint(userId, endpoint.trim());
            if (match.isPresent() && match.get().isActive()) {
                PushSubscriptionRecord rec = match.get();
                rec.setActive(false);
                rec.setUpdatedAt(now);
                subscriptionRepository.save(rec);
                deactivated = 1;
            }
        } else {
            List<PushSubscriptionRecord> all = subscriptionRepository.findByUserIdAndActiveTrue(userId);
            for (PushSubscriptionRecord rec : all) {
                rec.setActive(false);
                rec.setUpdatedAt(now);
                deactivated += 1;
            }
            if (!all.isEmpty()) {
                subscriptionRepository.saveAll(all);
            }
        }
        return Map.of("deactivated", deactivated, "activeDevices", subscriptionRepository.findByUserIdAndActiveTrue(userId).size());
    }

    public Map<String, Object> getStatus(String userId) {
        List<PushSubscriptionRecord> all = subscriptionRepository.findByUserId(userId);
        List<Map<String, Object>> devices = new ArrayList<>();
        Instant lastSuccess = null;
        Instant lastAttempt = null;
        boolean hasExpired = false;

        for (PushSubscriptionRecord rec : all) {
            if (rec.isActive()) {
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("subscriptionId", rec.getId());
                d.put("deviceLabel", rec.getDeviceLabel());
                d.put("browser", rec.getBrowser());
                d.put("active", rec.isActive());
                d.put("lastSuccessfulDelivery", rec.getLastSuccessfulDelivery());
                d.put("lastAttemptAt", rec.getLastAttemptAt());
                d.put("updatedAt", rec.getUpdatedAt());
                devices.add(d);
            } else if ("ENDPOINT_EXPIRED".equals(rec.getLastFailureReason())) {
                hasExpired = true;
            }
            if (rec.getLastSuccessfulDelivery() != null && (lastSuccess == null || rec.getLastSuccessfulDelivery().isAfter(lastSuccess))) {
                lastSuccess = rec.getLastSuccessfulDelivery();
            }
            if (rec.getLastAttemptAt() != null && (lastAttempt == null || rec.getLastAttemptAt().isAfter(lastAttempt))) {
                lastAttempt = rec.getLastAttemptAt();
            }
        }

        UserAccount user = userAccountRepository.findById(userId).orElse(null);
        List<PushDeliveryLog> recentLogs = deliveryLogRepository.findTop20ByUserIdOrderByAttemptedAtDesc(userId);

        Map<String, Object> status = new LinkedHashMap<>();
        status.put("vapidConfigured", isConfigured());
        status.put("publicKey", isConfigured() ? getPublicKey() : "");
        status.put("activeSubscriptions", devices.size());
        status.put("hasExpiredSubscription", hasExpired && devices.isEmpty());
        status.put("devices", devices);
        status.put("lastSuccessfulDelivery", lastSuccess);
        status.put("lastDeliveryAttempt", lastAttempt);
        status.put("preferences", user != null ? user.getNotificationPreferences() : null);
        status.put("recentDeliveries", recentLogs);
        return status;
    }

    public Map<String, Object> sendToUser(String userId, String title, String body, String url,
                                          String category, String idempotencyKey, boolean ignoreQuietHours) {
        if (!isBlank(idempotencyKey) && deliveryLogRepository.existsByIdempotencyKey(idempotencyKey)) {
            return Map.of("status", "DUPLICATE_SKIPPED", "sentCount", 0, "failedCount", 0);
        }

        Instant now = Instant.now();
        if (!ignoreQuietHours && isWithinQuietHours(userId, now)) {
            saveLog(userId, idempotencyKey, category, title, "SKIPPED_QUIET_HOURS", 0, 0, 0,
                    "Skipped during configured quiet hours.", now);
            return Map.of("status", "SKIPPED_QUIET_HOURS", "sentCount", 0, "failedCount", 0);
        }

        if (!isConfigured()) {
            saveLog(userId, idempotencyKey, category, title, "VAPID_UNCONFIGURED", 0, 0, 0,
                    "Backend VAPID keys are not configured.", now);
            return Map.of(
                    "status", "VAPID_UNCONFIGURED",
                    "backendAccepted", false,
                    "pushServiceAccepted", false,
                    "sentCount", 0,
                    "failedCount", 0,
                    "detail", "VAPID public/private keys are not configured on backend."
            );
        }

        List<PushSubscriptionRecord> subs = subscriptionRepository.findByUserIdAndActiveTrue(userId);
        if (subs.isEmpty()) {
            saveLog(userId, idempotencyKey, category, title, "NO_SUBSCRIPTIONS", 0, 0, 0,
                    "No active device push subscriptions registered for this account.", now);
            return Map.of(
                    "status", "NO_SUBSCRIPTIONS",
                    "backendAccepted", true,
                    "pushServiceAccepted", false,
                    "sentCount", 0,
                    "failedCount", 0,
                    "detail", "No active push subscriptions registered."
            );
        }

        int sent = 0;
        int failed = 0;
        int deactivated = 0;
        String lastErr = null;

        Map<String, Object> payloadMap = new LinkedHashMap<>();
        payloadMap.put("id", !isBlank(idempotencyKey) ? idempotencyKey : UUID.randomUUID().toString());
        payloadMap.put("title", title);
        payloadMap.put("body", body);
        payloadMap.put("url", isBlank(url) ? "/dashboard" : url);
        payloadMap.put("category", isBlank(category) ? "SYSTEM" : category);
        payloadMap.put("icon", "/icons/icon-192.png?v=3");
        payloadMap.put("badge", "/icons/maskable-192.png?v=3");
        payloadMap.put("timestamp", now.toEpochMilli());

        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(payloadMap);
        } catch (Exception ex) {
            payloadJson = "{\"title\":\"LIFEQUEST SYSTEM\",\"body\":\"Notification ready, Hunter!\"}";
        }

        for (PushSubscriptionRecord sub : subs) {
            sub.setLastAttemptAt(now);
            sub.setUpdatedAt(now);
            try {
                Notification notification = new Notification(
                        sub.getEndpoint(),
                        sub.getP256dh(),
                        sub.getAuth(),
                        payloadJson
                );
                HttpResponse response = dispatchPush(notification);
                int code = response.getStatusLine().getStatusCode();
                if (code >= 200 && code < 300) {
                    sent += 1;
                    sub.setLastSuccessfulDelivery(now);
                    sub.setLastFailureReason(null);
                } else if (code == 404 || code == 410) {
                    failed += 1;
                    deactivated += 1;
                    sub.setActive(false);
                    sub.setLastFailureReason("ENDPOINT_EXPIRED");
                    lastErr = "Push endpoint expired (HTTP " + code + ")";
                } else {
                    failed += 1;
                    sub.setLastFailureReason("HTTP_" + code);
                    lastErr = "Push service rejected request (HTTP " + code + ")";
                }
            } catch (Exception ex) {
                failed += 1;
                sub.setLastFailureReason("DELIVERY_EXCEPTION");
                lastErr = ex.getMessage();
            }
            subscriptionRepository.save(sub);
        }

        String status = sent > 0 && failed == 0 ? "SENT" : sent > 0 ? "PARTIAL" : "FAILED";
        saveLog(userId, idempotencyKey, category, title, status, sent, failed, deactivated,
                lastErr != null ? lastErr : ("Accepted by push service for " + sent + " device(s)."), now);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", status);
        out.put("backendAccepted", true);
        out.put("pushServiceAccepted", sent > 0);
        out.put("sentCount", sent);
        out.put("failedCount", failed);
        out.put("deactivatedCount", deactivated);
        out.put("lastAttemptAt", now);
        out.put("detail", lastErr != null ? lastErr : "Push service accepted payload for " + sent + " device(s).");
        return out;
    }

    protected HttpResponse dispatchPush(Notification notification) throws Exception {
        return pushService.send(notification);
    }

    public boolean isWithinQuietHours(String userId, Instant now) {
        UserAccount user = userAccountRepository.findById(userId).orElse(null);
        if (user == null || user.getNotificationPreferences() == null) return false;
        UserAccount.NotificationPreferences prefs = user.getNotificationPreferences();
        if (!prefs.isQuietHoursEnabled()) return false;
        try {
            ZoneId zone = ZoneId.of(isBlank(prefs.getTimezone()) ? "Asia/Kolkata" : prefs.getTimezone());
            LocalTime current = now.atZone(zone).toLocalTime();
            LocalTime start = LocalTime.parse(isBlank(prefs.getQuietHoursStart()) ? "22:00" : prefs.getQuietHoursStart());
            LocalTime end = LocalTime.parse(isBlank(prefs.getQuietHoursEnd()) ? "04:00" : prefs.getQuietHoursEnd());
            if (start.equals(end)) return false;
            if (start.isBefore(end)) {
                return !current.isBefore(start) && current.isBefore(end);
            }
            return !current.isBefore(start) || current.isBefore(end);
        } catch (Exception ex) {
            return false;
        }
    }

    private void saveLog(String userId, String idempotencyKey, String category, String title,
                         String status, int sent, int failed, int deactivated, String detail, Instant at) {
        try {
            PushDeliveryLog entry = new PushDeliveryLog();
            entry.setUserId(userId);
            entry.setIdempotencyKey(isBlank(idempotencyKey) ? null : idempotencyKey);
            entry.setCategory(category);
            entry.setTitle(title);
            entry.setStatus(status);
            entry.setSentCount(sent);
            entry.setFailedCount(failed);
            entry.setDeactivatedCount(deactivated);
            entry.setDetail(detail);
            entry.setAttemptedAt(at);
            deliveryLogRepository.save(entry);
        } catch (Exception ex) {
            log.debug("Could not persist push delivery log: {}", ex.getMessage());
        }
    }

    private static boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}
