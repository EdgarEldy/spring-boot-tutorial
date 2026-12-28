package com.edgareldy.springboottutorial.service;

import java.math.BigDecimal;

/**
 * Charges the amount of an order, or throws.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
public interface PaymentService {

    void charge(String orderNumber, BigDecimal amount);
}
