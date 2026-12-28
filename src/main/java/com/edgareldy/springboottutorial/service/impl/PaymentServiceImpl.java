package com.edgareldy.springboottutorial.service.impl;

import com.edgareldy.springboottutorial.client.PaymentGatewayClient;
import com.edgareldy.springboottutorial.client.PaymentRequest;
import com.edgareldy.springboottutorial.client.PaymentResult;
import com.edgareldy.springboottutorial.config.PaymentProperties;
import com.edgareldy.springboottutorial.exception.BusinessRuleException;
import com.edgareldy.springboottutorial.service.PaymentService;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/**
 * Calls the gateway with short timeouts: a refusal becomes a 422 and an unreachable
 * gateway a 503. Either exception rolls the checkout back.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@Service
@EnableConfigurationProperties(PaymentProperties.class)
public class PaymentServiceImpl implements PaymentService {

    private final PaymentGatewayClient client;

    public PaymentServiceImpl(PaymentProperties properties) {
        this.client = properties.baseUrl().isBlank() ? null : createClient(properties);
    }

    @Override
    public void charge(String orderNumber, BigDecimal amount) {
        if (client == null) {
            return;
        }
        PaymentResult result;
        try {
            result = client.pay(orderNumber, new PaymentRequest(orderNumber, amount));
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment gateway unavailable", ex);
        }
        if (result == null || !"APPROVED".equals(result.status())) {
            throw new BusinessRuleException("Payment declined");
        }
    }

    private static PaymentGatewayClient createClient(PaymentProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.timeout());
        requestFactory.setReadTimeout(properties.timeout());
        RestClient restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(PaymentGatewayClient.class);
    }
}
