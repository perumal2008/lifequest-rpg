package com.perumal.lifequest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.config.AppProperties;
import com.perumal.lifequest.model.PushSubscriptionRecord;
import com.perumal.lifequest.model.UserAccount;
import com.perumal.lifequest.repository.PushDeliveryLogRepository;
import com.perumal.lifequest.repository.PushSubscriptionRepository;
import com.perumal.lifequest.repository.UserAccountRepository;
import com.perumal.lifequest.service.WebPushService;
import nl.martijndwars.webpush.Notification;
import org.apache.http.HttpResponse;
import org.apache.http.ProtocolVersion;
import org.apache.http.message.BasicHttpResponse;
import org.apache.http.message.BasicStatusLine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Security;
import org.bouncycastle.jce.interfaces.ECPrivateKey;
import org.bouncycastle.jce.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class WebPushNotificationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserAccountRepository userAccountRepository;
    @Autowired private PushSubscriptionRepository pushSubscriptionRepository;
    @Autowired private PushDeliveryLogRepository pushDeliveryLogRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AppProperties appProperties;
    @Autowired private WebPushService webPushService;

    private String jwtToken;
    private String userId;

    @BeforeEach
    void setup() throws Exception {
        pushDeliveryLogRepository.deleteAll();
        pushSubscriptionRepository.deleteAll();
        userAccountRepository.deleteAll();

        // Generate valid ephemeral EC P-256 VAPID keys for test
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new org.bouncycastle.jce.provider.BouncyCastleProvider());
        }
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("EC", "BC");
        kpg.initialize(new ECGenParameterSpec("prime256v1"));
        KeyPair kp = kpg.generateKeyPair();
        byte[] pubRaw = ((ECPublicKey) kp.getPublic()).getQ().getEncoded(false);
        byte[] privRaw = ((ECPrivateKey) kp.getPrivate()).getD().toByteArray();
        appProperties.getWebpush().setEnabled(true);
        appProperties.getWebpush().setPublicKey(Base64.getUrlEncoder().withoutPadding().encodeToString(pubRaw));
        appProperties.getWebpush().setPrivateKey(Base64.getUrlEncoder().withoutPadding().encodeToString(privRaw));
        webPushService.rebuildClient();

        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"push-tester@lifequest.app\",\"password\":\"StrongPass123!\",\"playerName\":\"PushTester\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Map<?, ?> body = objectMapper.readValue(regRes.getResponse().getContentAsString(), Map.class);
        Map<?, ?> data = (Map<?, ?>) body.get("data");
        this.jwtToken = (String) data.get("accessToken");
        this.userId = (String) data.get("userId");
    }

    @Test
    void subscribeStatusPreferencesAndUnsubscribeWorkForMultipleDevices() throws Exception {
        // 1. Public VAPID key returned without private key
        mockMvc.perform(get("/api/notifications/vapid-public-key")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.configured").value(true))
                .andExpect(jsonPath("$.data.publicKey").isNotEmpty())
                .andExpect(jsonPath("$.data.privateKey").doesNotExist());

        // 2. Subscribe device 1
        String sub1 = """
                {
                  "endpoint": "https://fcm.googleapis.com/fcm/send/device-one-123",
                  "keys": {
                    "p256dh": "BNcRdreALRFXTkOOUHK1EtK2wtaz5Ry4YfYCA_0QTpQtUbVlUls0VJXg7A8u-Ts1XbjhazAkj7I99e8QcYP7DkM",
                    "auth": "tBHItJI5svbpez7KI4CCXg"
                  },
                  "deviceLabel": "Android PWA (Chrome)",
                  "browser": "Chrome"
                }
                """;
        mockMvc.perform(post("/api/notifications/subscribe")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sub1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(true));

        // 3. Re-subscribing same endpoint deduplicates cleanly
        mockMvc.perform(post("/api/notifications/subscribe")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sub1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(false));

        // 4. Subscribe device 2
        String sub2 = """
                {
                  "endpoint": "https://updates.push.services.mozilla.com/wpush/v2/device-two-456",
                  "keys": {
                    "p256dh": "BNcRdreALRFXTkOOUHK1EtK2wtaz5Ry4YfYCA_0QTpQtUbVlUls0VJXg7A8u-Ts1XbjhazAkj7I99e8QcYP7DkM",
                    "auth": "tBHItJI5svbpez7KI4CCXg"
                  },
                  "deviceLabel": "Desktop Web (Firefox)",
                  "browser": "Firefox"
                }
                """;
        mockMvc.perform(post("/api/notifications/subscribe")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sub2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(true));

        // 5. Status shows 2 active devices and does not expose raw p256dh/auth keys
        mockMvc.perform(get("/api/notifications/status")
                        .header("Authorization", "Bearer " + jwtToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeSubscriptions").value(2))
                .andExpect(jsonPath("$.data.devices[0].p256dh").doesNotExist())
                .andExpect(jsonPath("$.data.devices[0].auth").doesNotExist());

        // 6. PATCH preferences & quiet hours
        mockMvc.perform(patch("/api/notifications/preferences")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quietHoursEnabled\":true,\"quietHoursStart\":\"22:00\",\"quietHoursEnd\":\"04:00\",\"examPrepRemindersEnabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quietHoursEnabled").value(true))
                .andExpect(jsonPath("$.data.examPrepRemindersEnabled").value(false));

        // 7. Unsubscribe device 1 leaves device 2 active
        mockMvc.perform(post("/api/notifications/unsubscribe")
                        .header("Authorization", "Bearer " + jwtToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"endpoint\":\"https://fcm.googleapis.com/fcm/send/device-one-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deactivated").value(1))
                .andExpect(jsonPath("$.data.activeDevices").value(1));
    }

    @Test
    void expiredPushEndpointIsDeactivatedAndIdempotencyPreventsDuplicates() {
        PushSubscriptionRecord sub = new PushSubscriptionRecord();
        sub.setUserId(userId);
        sub.setEndpoint("https://fcm.googleapis.com/fcm/send/expired-endpoint");
        sub.setP256dh("BNcRdreALRFXTkOOUHK1EtK2wtaz5Ry4YfYCA_0QTpQtUbVlUls0VJXg7A8u-Ts1XbjhazAkj7I99e8QcYP7DkM");
        sub.setAuth("tBHItJI5svbpez7KI4CCXg");
        sub.setActive(true);
        sub.setCreatedAt(Instant.now());
        sub.setUpdatedAt(Instant.now());
        pushSubscriptionRepository.save(sub);

        WebPushService stubbedService = new WebPushService(
                appProperties, pushSubscriptionRepository, pushDeliveryLogRepository, userAccountRepository, objectMapper) {
            @Override
            protected HttpResponse dispatchPush(Notification notification) {
                return new BasicHttpResponse(new BasicStatusLine(new ProtocolVersion("HTTP", 1, 1), 410, "Gone"));
            }
        };
        stubbedService.init();

        Map<String, Object> result = stubbedService.sendToUser(
                userId, "LIFEQUEST SYSTEM", "Reminder", "/schedule", "SCHEDULE_REMINDER", "sched-key-1", true);
        assertThat(result.get("deactivatedCount")).isEqualTo(1);

        List<PushSubscriptionRecord> activeAfter = pushSubscriptionRepository.findByUserIdAndActiveTrue(userId);
        assertThat(activeAfter).isEmpty();

        // Duplicate idempotencyKey must be skipped cleanly
        Map<String, Object> dup = stubbedService.sendToUser(
                userId, "LIFEQUEST SYSTEM", "Reminder", "/schedule", "SCHEDULE_REMINDER", "sched-key-1", true);
        assertThat(dup.get("status")).isEqualTo("DUPLICATE_SKIPPED");
    }
}
