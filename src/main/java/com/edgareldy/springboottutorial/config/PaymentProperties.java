package com.edgareldy.springboottutorial.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Where the payment gateway is. With a blank base URL no gateway is called and every
 * payment is approved, so that the tutorial runs without one.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@ConfigurationProperties(prefix = "app.payment")
public record PaymentProperties(
        @DefaultValue("") String baseUrl,
        @DefaultValue("2s") Duration timeout
) {
}
