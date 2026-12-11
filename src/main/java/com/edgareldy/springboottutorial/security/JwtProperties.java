package com.edgareldy.springboottutorial.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe binding of the {@code jwt.*} properties ({@code jwt.secret},
 * {@code jwt.expiration-ms}, {@code jwt.refresh-expiration-ms}), replacing
 * two separate {@code @Value} injections in {@link JwtService}. Registered
 * via {@code @EnableConfigurationProperties} on {@code SecurityConfig} rather
 * than {@code @ConfigurationPropertiesScan} on the application class, to
 * keep this branch's JWT-specific wiring self-contained in its own files.
 * The compact constructor enforces a 32-character minimum so the application
 * fails at startup when the secret is absent or too short to be safe for
 * HMAC-SHA256.
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@ConfigurationProperties(prefix = "jwt")
@Validated
public record JwtProperties(String secret, long expirationMs, long refreshExpirationMs) {

    private static final int MIN_SECRET_LENGTH = 32;

    public JwtProperties {
        if (secret == null || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalArgumentException(
                    "jwt.secret must be at least " + MIN_SECRET_LENGTH + " characters");
        }
    }
}
