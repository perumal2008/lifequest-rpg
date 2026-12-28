package com.perumal.lifequest;

import com.perumal.lifequest.controller.HealthController;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class HealthAndRecoveryTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void healthLiveAndReady_arePermittedWithoutAuth_andReportStatus() throws Exception {
        mockMvc.perform(get("/api/health/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LIVE"))
                .andExpect(jsonPath("$.data.service").value("lifequest-backend"));

        mockMvc.perform(get("/api/health/ready"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("READY"))
                .andExpect(jsonPath("$.data.database").value("UP"));
    }

    @Test
    void healthReady_returns503WhenMongoUnavailable_withoutLeakingCredentials() {
        MongoTemplate brokenMongo = mock(MongoTemplate.class);
        when(brokenMongo.executeCommand(any(Document.class)))
                .thenThrow(new RuntimeException("mongodb+srv://secret:pass@cluster0.example.net timed out"));

        HealthController controller = new HealthController(brokenMongo);
        var response = controller.ready();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().data().get("database")).isEqualTo("DOWN");
        assertThat(response.getBody().data().get("status")).isEqualTo("UNAVAILABLE");
        assertThat(response.getBody().data().toString()).doesNotContain("secret:pass");
    }
}
