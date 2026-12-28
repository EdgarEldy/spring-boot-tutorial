package com.edgareldy.springboottutorial.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

/**
 * Body sent to the payment gateway.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
public record PaymentRequest(
        @JsonProperty("order_number") String orderNumber,
        BigDecimal amount
) {
}
