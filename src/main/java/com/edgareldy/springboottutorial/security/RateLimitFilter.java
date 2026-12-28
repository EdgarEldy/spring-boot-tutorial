package com.edgareldy.springboottutorial.security;

import com.edgareldy.springboottutorial.dto.common.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

/**
 * Token bucket (Bucket4j) per client address and endpoint on the routes where
 * guessing or flooding pays off. Buckets live in memory, so each instance counts
 * on its own. Deliberately not a bean: {@code SecurityConfig} adds it to the chain.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> LIMITED_PATHS = Set.of(
            "/api/v1/auth/login", "/api/v1/auth/register", "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password", "/api/v1/auth/activate-account");
    private static final String PASSWORD_RESET_PREFIX = "/api/v1/password-reset/";

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final Cache<String, Bucket> buckets;

    public RateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        // An idle bucket is full again after one period, so it can be forgotten.
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.period())
                .maximumSize(10_000)
                .build();
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        // Decoded path, so that an encoded character cannot sidestep the limit.
        String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
        boolean limited = HttpMethod.POST.matches(request.getMethod())
                && (LIMITED_PATHS.contains(path) || path.startsWith(PASSWORD_RESET_PREFIX));
        if (!limited) {
            filterChain.doFilter(request, response);
            return;
        }
        Bucket bucket = buckets.get(request.getRemoteAddr() + " " + path, key -> newBucket());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (probe.isConsumed()) {
            filterChain.doFilter(request, response);
            return;
        }
        long retryAfter = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1;
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfter));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error("Too many requests")));
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(limit -> limit.capacity(properties.capacity())
                        .refillGreedy(properties.capacity(), properties.period()))
                .build();
    }
}
