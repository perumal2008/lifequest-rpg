package com.perumal.lifequest;

import com.perumal.lifequest.controller.HealthController;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthControllerTest {

    @Test
    void healthHandlesAtlasIntegerAndLocalDoublePingResponses() {
        MongoTemplate mongoTemplate = mock(MongoTemplate.class);
        HealthController controller = new HealthController(mongoTemplate);

        // MongoDB Atlas shared proxies return { ok: 1 } as Integer
        when(mongoTemplate.executeCommand(any(Document.class))).thenReturn(new Document("ok", 1));
        var atlasBody = controller.health().getBody();
        assertThat(atlasBody).isNotNull();
        assertThat(atlasBody.data().get("database")).isEqualTo("UP");

        // Standalone mongod returns { ok: 1.0 } as Double
        when(mongoTemplate.executeCommand(any(Document.class))).thenReturn(new Document("ok", 1.0));
        var localBody = controller.health().getBody();
        assertThat(localBody).isNotNull();
        assertThat(localBody.data().get("database")).isEqualTo("UP");

        // Connection errors report DOWN cleanly
        when(mongoTemplate.executeCommand(any(Document.class))).thenThrow(new RuntimeException("connection lost"));
        var downBody = controller.health().getBody();
        assertThat(downBody).isNotNull();
        assertThat(downBody.data().get("database")).isEqualTo("DOWN");
        assertThat(downBody.data().get("databaseError")).isEqualTo("connection lost");
    }
}
