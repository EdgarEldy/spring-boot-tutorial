package com.edgareldy.springboottutorial.client;

/**
 * Answer of the payment gateway, {@code APPROVED} or anything else for a refusal.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
public record PaymentResult(String status) {
}
