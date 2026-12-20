package com.perumal.lifequest.config;

import com.mongodb.MongoClientSettings;
import org.springframework.boot.autoconfigure.mongo.MongoClientSettingsBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class MongoPerformanceConfig {

    @Bean
    public MongoClientSettingsBuilderCustomizer mongoPoolCustomizer() {
        return (MongoClientSettings.Builder builder) -> builder
                .applyToConnectionPoolSettings(pool -> pool
                        .minSize(2)
                        .maxSize(15)
                        .maxWaitTime(5, TimeUnit.SECONDS)
                        .maxConnectionIdleTime(60, TimeUnit.SECONDS))
                .applyToSocketSettings(socket -> socket
                        .connectTimeout(5, TimeUnit.SECONDS)
                        .readTimeout(15, TimeUnit.SECONDS))
                .applyToClusterSettings(cluster -> cluster
                        .serverSelectionTimeout(8, TimeUnit.SECONDS));
    }
}
