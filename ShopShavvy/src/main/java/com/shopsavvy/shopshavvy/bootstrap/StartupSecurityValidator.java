package com.shopsavvy.shopshavvy.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Order(1)
@Slf4j
@RequiredArgsConstructor
public class StartupSecurityValidator implements ApplicationRunner {

    private final Environment environment;

    private static final List<String> REQUIRED_ENV_VARS = List.of(
            "JWT_SECRET_KEY",
            "SPRING_DATASOURCE_PASSWORD",
            "ADMIN_PASSWORD",
            "APP_PASSWORD",
            "SUPPORT_EMAIL"
    );

    @Override
    public void run(ApplicationArguments args) {
        log.info("Validating required environment variables / properties...");
        List<String> missing = REQUIRED_ENV_VARS.stream()
                .filter(key -> {
                    String val = environment.getProperty(key);
                    return val == null || val.isBlank();
                })
                .toList();

        if (!missing.isEmpty()) {
            throw new IllegalStateException(
                    "Application startup aborted. Missing required " +
                            "environment variables / properties: " + missing +
                            ". Check your .env or application properties.");
        }
        log.info("All required environment variables / properties are present.");
    }
}
