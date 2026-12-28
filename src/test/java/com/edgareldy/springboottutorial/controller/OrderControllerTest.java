package com.edgareldy.springboottutorial.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.edgareldy.springboottutorial.dto.common.PageResponse;
import com.edgareldy.springboottutorial.dto.order.CustomerOrdersResponse;
import com.edgareldy.springboottutorial.dto.order.OrderCustomerResponse;
import com.edgareldy.springboottutorial.dto.order.OrderItemResponse;
import com.edgareldy.springboottutorial.dto.order.OrderRequest;
import com.edgareldy.springboottutorial.dto.order.OrderResponse;
import com.edgareldy.springboottutorial.dto.order.OrderedProductResponse;
import com.edgareldy.springboottutorial.dto.product.ProductResponse;
import com.edgareldy.springboottutorial.exception.BusinessRuleException;
import com.edgareldy.springboottutorial.exception.ResourceNotFoundException;
import com.edgareldy.springboottutorial.security.JwtService;
import com.edgareldy.springboottutorial.service.BlacklistedTokenService;
import com.edgareldy.springboottutorial.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * MockMvc integration tests for {@link OrderController}, with
 * {@link OrderService} mocked. Security filters are disabled: this
 * endpoint's authorization rules (authenticated GET, ADMIN-only writes) are
 * SecurityConfig's responsibility, not this controller's, and are covered
 * separately.
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OrderService orderService;

    // Unused directly: JwtAuthFilter (a Filter, auto-included by @WebMvcTest
    // regardless of addFilters) needs these to construct, even though the
    // filter chain never actually runs in this test.
    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private BlacklistedTokenService blacklistedTokenService;

    private static OrderCustomerResponse sampleCustomer() {
        return new OrderCustomerResponse(
                1L, "Ada", "Lovelace", "+1 202-555-0100", "ada@example.com", "1 Analytical Engine Way");
    }

    private static OrderResponse sampleResponse() {
        ProductResponse product = new ProductResponse(
                1L, "Keyboard", new BigDecimal("50.00"), null, true, 0, 1L, "Electronics", List.of());
        return new OrderResponse(1L, sampleCustomer(), product, 2,
                "ORD-TEST-0001", "PENDING", new BigDecimal("100.00"), List.of());
    }

    private static OrderResponse sampleCheckoutResponse() {
        OrderItemResponse item = new OrderItemResponse(
                1L, 1L, "Keyboard", new BigDecimal("50.00"), 2, new BigDecimal("100.00"));
        return new OrderResponse(1L, null, null, 2,
                "ORD-TEST-0001", "PENDING", new BigDecimal("100.00"), List.of(item));
    }

    private static PageResponse<CustomerOrdersResponse> sampleGroupedPage() {
        CustomerOrdersResponse entry = new CustomerOrdersResponse(
                sampleCustomer(),
                List.of(new OrderedProductResponse(1L, 1L, "Keyboard", new BigDecimal("50.00"), 2, new BigDecimal("100.00")),
                        new OrderedProductResponse(2L, 2L, "Desk", new BigDecimal("200.00"), 1, new BigDecimal("200.00"))),
                new BigDecimal("300.00"));
        return new PageResponse<>(List.of(entry), 0, 20, 1, 1);
    }

    @Test
    void _01_ShouldReturnOrdersGroupedByCustomer_WhenNoFilterGiven() throws Exception {
        when(orderService.findAllGroupedByCustomer(isNull(), isNull(), any())).thenReturn(sampleGroupedPage());

        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].customer.first_name").value("Ada"))
                .andExpect(jsonPath("$.data.content[0].customer.products").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].products.length()").value(2))
                .andExpect(jsonPath("$.data.content[0].products[0].order_id").value(1))
                .andExpect(jsonPath("$.data.content[0].products[0].product_name").value("Keyboard"))
                .andExpect(jsonPath("$.data.content[0].products[0].unit_price").value(50.00))
                .andExpect(jsonPath("$.data.content[0].products[0].quantity").value(2))
                .andExpect(jsonPath("$.data.content[0].products[0].total").value(100.00))
                .andExpect(jsonPath("$.data.content[0].products[1].product_id").value(2))
                .andExpect(jsonPath("$.data.content[0].total").value(300.00));
    }

    @Test
    void _02_ShouldForwardFilters_WhenCustomerAndProductGiven() throws Exception {
        when(orderService.findAllGroupedByCustomer(eq(1L), eq(1L), any())).thenReturn(sampleGroupedPage());

        mockMvc.perform(get("/api/v1/orders").param("customerId", "1").param("productId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].customer.first_name").value("Ada"));
    }

    @Test
    void _03_ShouldReturn200_WhenOrderFound() throws Exception {
        when(orderService.findById(1L)).thenReturn(sampleResponse());

        mockMvc.perform(get("/api/v1/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.order_number").value("ORD-TEST-0001"))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.total_amount").value(100.00))
                .andExpect(jsonPath("$.data.items").isArray());
    }

    @Test
    void _03b_ShouldReturn404_WhenOrderMissing() throws Exception {
        when(orderService.findById(99L)).thenThrow(new ResourceNotFoundException("Order not found with id 99"));

        mockMvc.perform(get("/api/v1/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void _04_ShouldReturn201_WhenCheckoutSucceeds() throws Exception {
        when(orderService.checkout("alice", null)).thenReturn(sampleCheckoutResponse());

        mockMvc.perform(post("/api/v1/orders"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.order_number").value("ORD-TEST-0001"))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.total_amount").value(100.00))
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.items[0].product_name").value("Keyboard"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void _05_ShouldReturn422_WhenCartIsEmpty() throws Exception {
        when(orderService.checkout("alice", null)).thenThrow(new BusinessRuleException("Cart is empty"));

        mockMvc.perform(post("/api/v1/orders"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void _06_ShouldReturn404_WhenCartNotFound() throws Exception {
        when(orderService.checkout("alice", null))
                .thenThrow(new ResourceNotFoundException("Cart not found for user: alice"));

        mockMvc.perform(post("/api/v1/orders"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _07_ShouldReturn200_WhenUpdateRequestValid() throws Exception {
        when(orderService.update(eq(1L), any())).thenReturn(sampleResponse());

        mockMvc.perform(put("/api/v1/orders/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OrderRequest(1L, 1L, 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(2));
    }

    @Test
    void _08_ShouldReturn404_WhenOrderMissingOnUpdate() throws Exception {
        when(orderService.update(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("Order not found with id 99"));

        mockMvc.perform(put("/api/v1/orders/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OrderRequest(1L, 1L, 2))))
                .andExpect(status().isNotFound());
    }

    @Test
    void _09_ShouldReturn200_WhenDeleteSucceeds() throws Exception {
        mockMvc.perform(delete("/api/v1/orders/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void _10_ShouldReturn404_WhenOrderMissingOnDelete() throws Exception {
        doThrow(new ResourceNotFoundException("Order not found with id 99"))
                .when(orderService).delete(99L);

        mockMvc.perform(delete("/api/v1/orders/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }
}
