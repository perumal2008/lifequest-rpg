package com.perumal.lifequest;

import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.config.SeedDataInitializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.security.dev-return-reset-token=false",
        "app.security.auth-rate-limit-per-minute=5"
})
class SecurityAndRateLimitTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private MongoTemplate mongoTemplate;
    @Autowired private SeedDataInitializer seedDataInitializer;

    @BeforeEach
    void cleanDb() {
        for (String name : mongoTemplate.getCollectionNames()) {
            mongoTemplate.dropCollection(name);
        }
        seedDataInitializer.seedSkills();
        seedDataInitializer.seedAchievements();
    }

    @Test
    void unauthenticatedProtectedEndpointsReturn401AndForgotPasswordHidesTokenInProdMode() throws Exception {
        mockMvc.perform(get("/api/player/profile"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/missions"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"playerName\":\"SecUser\",\"email\":\"sec@example.com\",\"password\":\"StrongPass123!\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sec@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.resetTokenPreview").doesNotExist());
    }

    @Test
    void authRateLimiterBlocksExcessiveRequestsWith429() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", "198.51.100.77")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"nobody@example.com\",\"password\":\"wrongpass1\"}"))
                    .andExpect(status().isUnauthorized());
        }

        // 6th auth request from same IP within 60s must be rate limited
        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"wrongpass1\"}"))
                .andExpect(status().isTooManyRequests());
    }
}
