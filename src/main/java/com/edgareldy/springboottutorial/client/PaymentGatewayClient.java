package com.edgareldy.springboottutorial.client;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.PostExchange;

/**
 * HTTP interface of the payment gateway: Spring generates the implementation on top
 * of {@code RestClient}.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
public interface PaymentGatewayClient {

    @PostExchange("/payments")
    PaymentResult pay(@RequestHeader("Idempotency-Key") String orderNumber, @RequestBody PaymentRequest request);
}
