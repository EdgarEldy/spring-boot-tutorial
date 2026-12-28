package com.edgareldy.springboottutorial.security;

import com.edgareldy.springboottutorial.service.BlacklistedTokenService;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Beans of the default authentication mode, Spring Security's OAuth2 Resource
 * Server: the framework reads and verifies the bearer token, and this class only
 * states which key to use and which tokens to refuse.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@Configuration
@ConditionalOnProperty(name = "app.security.jwt-mode", havingValue = "resource-server", matchIfMissing = true)
public class JwtResourceServerConfig {

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties properties, BlacklistedTokenService blacklistedTokenService) {
        SecretKey key = Keys.hmacShaKeyFor(properties.secret().getBytes());
        // JwtService lets jjwt pick the HMAC algorithm from the key length: mirror it.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(macAlgorithmFor(key.getEncoded().length))
                .build();
        OAuth2TokenValidator<Jwt> notARefreshToken = jwt -> "refresh".equals(jwt.getClaimAsString("token_type"))
                ? OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"))
                : OAuth2TokenValidatorResult.success();
        // Logout blacklists the token's jti until it expires.
        OAuth2TokenValidator<Jwt> notLoggedOut = jwt -> jwt.getId() != null
                && blacklistedTokenService.isBlacklisted(jwt.getId())
                ? OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"))
                : OAuth2TokenValidatorResult.success();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(java.time.Duration.ZERO), notARefreshToken, notLoggedOut));
        return decoder;
    }

    private MacAlgorithm macAlgorithmFor(int keyLength) {
        if (keyLength >= 64) {
            return MacAlgorithm.HS512;
        }
        return keyLength >= 48 ? MacAlgorithm.HS384 : MacAlgorithm.HS256;
    }
}
