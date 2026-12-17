package com.perumal.lifequest;

import com.perumal.lifequest.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class LifequestApplication {
    public static void main(String[] args) {
        SpringApplication.run(LifequestApplication.class, args);
    }
}
