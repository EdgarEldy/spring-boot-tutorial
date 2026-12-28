package com.edgareldy.springboottutorial.config;

import com.edgareldy.springboottutorial.security.JwtAccessDeniedHandler;
import com.edgareldy.springboottutorial.security.JwtAuthFilter;
import com.edgareldy.springboottutorial.security.JwtAuthenticationEntryPoint;
import com.edgareldy.springboottutorial.security.JwtProperties;
import com.edgareldy.springboottutorial.security.JwtResourceServerConfig;
import com.edgareldy.springboottutorial.security.RateLimitFilter;
import com.edgareldy.springboottutorial.security.RateLimitProperties;
import com.edgareldy.springboottutorial.security.UserDetailsJwtConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import static org.springframework.security.config.Customizer.withDefaults;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.util.UrlPathHelper;

/**
 * Wires Spring Security into a stateless, JWT-based API: no session, no
 * CSRF (there is no browser session/cookie to protect), bearer tokens checked by
 * the OAuth2 Resource Server (or by the deprecated {@link JwtAuthFilter} when
 * {@code app.security.jwt-mode=filter}), a rate limit on sensitive routes, and one authorization rule per endpoint group
 * matching the table in the README's feature/auth section.
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties({JwtProperties.class, RateLimitProperties.class})
@Import({JwtResourceServerConfig.class, UserDetailsJwtConverter.class})
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String REFRESH_PATH = "/api/v1/auth/refresh-token";

    private final ObjectProvider<JwtAuthFilter> jwtAuthFilter;
    private final ObjectProvider<JwtDecoder> jwtDecoder;
    private final ObjectProvider<UserDetailsJwtConverter> jwtConverter;
    private final RateLimitProperties rateLimitProperties;
    private final ObjectMapper objectMapper;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;
    private final JwtAccessDeniedHandler accessDeniedHandler;
    private final UserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/forgot-password", "/api/v1/auth/reset-password",
                                "/api/v1/auth/refresh-token")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/activate-account")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/password-reset/**")
                        .permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/actuator/health")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/categories/**", "/api/v1/products/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/categories/**", "/api/v1/products/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/categories/**", "/api/v1/products/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/categories/**", "/api/v1/products/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/orders", "/api/v1/orders/**")
                        .hasAnyRole("USER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/orders")
                        .hasRole("USER")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/orders/*/status")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/orders/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/orders/**")
                        .hasRole("ADMIN")
                        // Customer records hold personal data: reading them is ADMIN only too.
                        .requestMatchers(HttpMethod.GET, "/api/v1/customers/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/customers/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/customers/**")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/customers/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/v1/cart/**")
                        .hasRole("USER")
                        .anyRequest()
                        .authenticated());

        JwtAuthFilter legacyFilter = jwtAuthFilter.getIfAvailable();
        if (legacyFilter != null) {
            http.addFilterBefore(legacyFilter, UsernamePasswordAuthenticationFilter.class);
        } else {
            DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();
            http.oauth2ResourceServer(resourceServer -> resourceServer
                    // This route carries a refresh token in the header: AuthService checks it,
                    // the resource server must not try to authenticate with it.
                    .bearerTokenResolver(request -> REFRESH_PATH.equals(
                            UrlPathHelper.defaultInstance.getPathWithinApplication(request))
                            ? null : headerResolver.resolve(request))
                    .authenticationEntryPoint(authenticationEntryPoint)
                    .accessDeniedHandler(accessDeniedHandler)
                    .jwt(jwt -> jwt
                            .decoder(jwtDecoder.getObject())
                            .jwtAuthenticationConverter(jwtConverter.getObject())));
        }
        if (rateLimitProperties.enabled()) {
            http.addFilterBefore(new RateLimitFilter(rateLimitProperties, objectMapper),
                    UsernamePasswordAuthenticationFilter.class);
        }
        return http.build();
    }
}
