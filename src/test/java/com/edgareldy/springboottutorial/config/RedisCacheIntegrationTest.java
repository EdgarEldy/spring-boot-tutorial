package com.edgareldy.springboottutorial.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Verifies against a real Redis that a record survives the cache round trip,
 * and that the Prometheus registry is wired.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@ActiveProfiles("test")
@SpringBootTest(properties = "app.cache.type=redis")
@AutoConfigureObservability(tracing = false)
@Import(RedisCacheIntegrationTest.Containers.class)
class RedisCacheIntegrationTest {

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private PrometheusMeterRegistry prometheusMeterRegistry;

    @Test
    void _01_ShouldReturnAnEqualRecord_WhenReadBackFromRedis() {
        assertThat(cacheManager).isInstanceOf(RedisCacheManager.class);
        Sample sample = new Sample(1L, new BigDecimal("12.50"), Instant.parse("2026-12-28T10:00:00Z"), List.of("a"));
        Cache cache = cacheManager.getCache("products");

        cache.put(1L, sample);

        assertThat(cache.get(1L, Sample.class)).isEqualTo(sample);
    }

    @Test
    void _02_ShouldExposeAPrometheusRegistry() {
        assertThat(prometheusMeterRegistry.scrape()).contains("jvm_memory_used_bytes");
    }

    /**
     * Value type standing in for the cached response records.
     * <p>
     * Created edgar.muhamyangabo on 12/28/26
     * Author : edgar.muhamyangabo
     * Date : 12/28/26
     * Project : spring-boot-tutorial
     */
    record Sample(Long id, BigDecimal price, Instant createdAt, List<String> tags) {
    }

    /**
     * PostgreSQL and Redis containers backing this test.
     * <p>
     * Created edgar.muhamyangabo on 12/28/26
     * Author : edgar.muhamyangabo
     * Date : 12/28/26
     * Project : spring-boot-tutorial
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class Containers {

        @Bean
        @ServiceConnection
        PostgreSQLContainer<?> postgresContainer() {
            return new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));
        }

        @Bean
        @ServiceConnection(name = "redis")
        GenericContainer<?> redisContainer() {
            return new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);
        }
    }
}
