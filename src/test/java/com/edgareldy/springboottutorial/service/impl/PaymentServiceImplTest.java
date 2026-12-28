package com.edgareldy.springboottutorial.service.impl;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.edgareldy.springboottutorial.config.PaymentProperties;
import com.edgareldy.springboottutorial.exception.BusinessRuleException;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.server.ResponseStatusException;

/**
 * Exercises the payment client against a WireMock gateway over real HTTP.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
class PaymentServiceImplTest {

    @RegisterExtension
    static final WireMockExtension GATEWAY = WireMockExtension.newInstance()
            .options(options().dynamicPort())
            .build();

    // Generous by default: the first call of a JVM can take more than a second on a loaded machine.
    private PaymentServiceImpl service() {
        return service(Duration.ofSeconds(10));
    }

    private PaymentServiceImpl service(Duration timeout) {
        return new PaymentServiceImpl(new PaymentProperties(GATEWAY.baseUrl(), timeout));
    }

    @Test
    void _01_ShouldSucceed_WhenTheGatewayApproves() {
        GATEWAY.stubFor(post(urlEqualTo("/payments")).willReturn(okJson("{\"status\":\"APPROVED\"}")));

        assertThatCode(() -> service().charge("ORD-1", BigDecimal.TEN)).doesNotThrowAnyException();
        GATEWAY.verify(postRequestedFor(urlEqualTo("/payments")).withHeader("Idempotency-Key", equalTo("ORD-1")));
    }

    @Test
    void _02_ShouldRefuse_WhenTheGatewayDeclines() {
        GATEWAY.stubFor(post(urlEqualTo("/payments")).willReturn(okJson("{\"status\":\"DECLINED\"}")));

        assertThatThrownBy(() -> service().charge("ORD-2", BigDecimal.TEN))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void _03_ShouldAnswerUnavailable_WhenTheGatewayIsTooSlow() {
        GATEWAY.stubFor(post(urlEqualTo("/payments")).willReturn(aResponse().withFixedDelay(2000)));

        assertThatThrownBy(() -> service(Duration.ofMillis(500)).charge("ORD-3", BigDecimal.TEN))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void _04_ShouldCallNothing_WhenNoGatewayIsConfigured() {
        PaymentServiceImpl disabled = new PaymentServiceImpl(new PaymentProperties("", Duration.ofSeconds(1)));

        assertThatCode(() -> disabled.charge("ORD-4", BigDecimal.TEN)).doesNotThrowAnyException();
    }
}
