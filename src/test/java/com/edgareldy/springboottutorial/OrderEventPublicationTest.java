package com.edgareldy.springboottutorial;

import static org.assertj.core.api.Assertions.assertThat;

import com.edgareldy.springboottutorial.dto.category.CategoryRequest;
import com.edgareldy.springboottutorial.dto.customer.CustomerRequest;
import com.edgareldy.springboottutorial.dto.order.OrderRequest;
import com.edgareldy.springboottutorial.dto.product.ProductRequest;
import com.edgareldy.springboottutorial.service.CategoryService;
import com.edgareldy.springboottutorial.service.CustomerService;
import com.edgareldy.springboottutorial.service.OrderService;
import com.edgareldy.springboottutorial.service.ProductService;
import java.math.BigDecimal;
import java.time.Duration;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Creates an order against a real database, so that the event publication
 * registry and its table are exercised together with the order event.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@ActiveProfiles("test")
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OrderEventPublicationTest {

    @Autowired
    private CategoryService categoryService;
    @Autowired
    private ProductService productService;
    @Autowired
    private CustomerService customerService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void _01_ShouldRecordAndCompleteThePublication_WhenAnOrderIsCreated() {
        Long categoryId = categoryService.create(new CategoryRequest("Events")).id();
        Long productId = productService.create(
                new ProductRequest(categoryId, "Cable", null, BigDecimal.TEN, 5)).id();
        Long customerId = customerService.create(
                new CustomerRequest("Ada", "Lovelace", "+230 5555 0001", "events@example.com", "Here")).id();

        orderService.create(new OrderRequest(customerId, productId, 2));

        // The listener runs on another thread: the publication is completed shortly after.
        Awaitility.await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(jdbcTemplate.queryForObject(
                "SELECT count(*) FROM event_publication WHERE completion_date IS NOT NULL", Integer.class))
                .isPositive());
    }
}
