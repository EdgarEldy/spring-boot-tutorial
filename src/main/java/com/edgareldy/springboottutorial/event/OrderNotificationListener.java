package com.edgareldy.springboottutorial.event;

import com.edgareldy.springboottutorial.entity.Order;
import com.edgareldy.springboottutorial.entity.user.AppUser;
import com.edgareldy.springboottutorial.exception.ResourceNotFoundException;
import com.edgareldy.springboottutorial.repository.OrderRepository;
import com.edgareldy.springboottutorial.service.OrderEmailService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Sends the order notifications through Spring Modulith. {@code @ApplicationModuleListener}
 * runs after the commit, on another thread and in its own transaction, while the event
 * publication registry keeps the event until this method returns: one interrupted by a
 * crash is delivered again at the next start.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@Component
@ConditionalOnProperty(name = "app.notifications.listener", havingValue = "modulith", matchIfMissing = true)
@RequiredArgsConstructor
public class OrderNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(OrderNotificationListener.class);

    private final OrderRepository orderRepository;
    private final OrderEmailService orderEmailService;

    @Async("emailTaskExecutor")
    @ApplicationModuleListener
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order {} created, sending notifications", event.orderNumber());
        Order order = orderRepository.findByIdWithItemsAndUser(event.orderId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found after commit: " + event.orderId()));
        AppUser user = order.getUser();
        if (user != null) {
            orderEmailService.sendOrderConfirmation(user, order);
        }
        orderEmailService.sendAdminNotification(order);
    }
}
