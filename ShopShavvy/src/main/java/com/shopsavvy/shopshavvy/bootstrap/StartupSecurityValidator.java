package com.shopsavvy.shopshavvy.bootstrap;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(1)
@Slf4j
public class StartupSecurityValidator implements ApplicationRunner {

    private static final List<String> REQUIRED_ENV_VARS = List.of(
            "JWT_SECRET_KEY",
            "SPRING_DATASOURCE_PASSWORD",
            "ADMIN_PASSWORD",
            "APP_PASSWORD",
            "SUPPORT_EMAIL"
    );

    @Override
    public void run(ApplicationArguments args) {
        log.info("Validating required environment variables...");
        List<String> missing = REQUIRED_ENV_VARS.stream()
                .filter(key -> {
                    String val = System.getenv(key);
                    return val == null || val.isBlank();
                })
                .toList();

        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "Application startup aborted. Missing required " +
                            "environment variables: " + missing +
                            ". Check your .env file.");
        }
        log.info("All required environment variables are present.");
    }
}