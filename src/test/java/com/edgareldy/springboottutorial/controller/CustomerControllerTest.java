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
import com.edgareldy.springboottutorial.dto.customer.CustomerRequest;
import com.edgareldy.springboottutorial.dto.customer.CustomerResponse;
import com.edgareldy.springboottutorial.dto.order.OrderCustomerResponse;
import com.edgareldy.springboottutorial.dto.order.OrderResponse;
import com.edgareldy.springboottutorial.dto.order.OrderedProductResponse;
import com.edgareldy.springboottutorial.dto.product.ProductResponse;
import com.edgareldy.springboottutorial.exception.BusinessRuleException;
import com.edgareldy.springboottutorial.exception.ResourceNotFoundException;
import com.edgareldy.springboottutorial.security.JwtService;
import com.edgareldy.springboottutorial.service.BlacklistedTokenService;
import com.edgareldy.springboottutorial.service.CustomerService;
import com.edgareldy.springboottutorial.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * MockMvc integration tests for {@link CustomerController}, with
 * {@link CustomerService} mocked. Security filters are disabled: this
 * endpoint's authorization rules (authenticated GET, ADMIN-only writes) are
 * SecurityConfig's responsibility, not this controller's, and are covered
 * separately.
 * <p>
 * Created edgar.muhamyangabo on 7/4/26
 * Author : edgar.muhamyangabo
 * Date : 7/4/26
 * Project : spring-boot-tutorial
 */
@WebMvcTest(CustomerController.class)
@AutoConfigureMockMvc(addFilters = false)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CustomerService customerService;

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

    private static CustomerRequest validRequest() {
        return new CustomerRequest("Ada", "Lovelace", "+1 202-555-0100", "ada@example.com", "1 Analytical Engine Way");
    }

    private static CustomerResponse savedResponse() {
        return new CustomerResponse(
                1L, "Ada", "Lovelace", "+1 202-555-0100", "ada@example.com", "1 Analytical Engine Way",
                List.of(new OrderedProductResponse(7L, 3L, "Keyboard", new BigDecimal("50.00"), 2, new BigDecimal("100.00"))),
                new BigDecimal("100.00"));
    }

    @Test
    void _01_ShouldPassNullSearch_WhenNoSearchTermGiven() throws Exception {
        PageResponse<CustomerResponse> page = new PageResponse<>(List.of(savedResponse()), 0, 20, 1, 1);
        when(customerService.findAll(isNull(), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].last_name").value("Lovelace"))
                .andExpect(jsonPath("$.data.content[0].products[0].order_id").value(7))
                .andExpect(jsonPath("$.data.content[0].products[0].product_name").value("Keyboard"))
                .andExpect(jsonPath("$.data.content[0].products[0].quantity").value(2))
                .andExpect(jsonPath("$.data.content[0].products[0].total").value(100.0))
                .andExpect(jsonPath("$.data.content[0].total").value(100.0));
    }

    @Test
    void _02_ShouldForwardSearchTerm_WhenSearchTermGiven() throws Exception {
        PageResponse<CustomerResponse> page = new PageResponse<>(List.of(savedResponse()), 0, 20, 1, 1);
        when(customerService.findAll(eq("lovelace"), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/customers").param("search", "lovelace"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].first_name").value("Ada"));
    }

    @Test
    void _03_ShouldReturn404_WhenCustomerMissing() throws Exception {
        when(customerService.findById(99L)).thenThrow(new ResourceNotFoundException("Customer not found with id 99"));

        mockMvc.perform(get("/api/v1/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _04_ShouldReturn201_WhenCreateRequestValid() throws Exception {
        when(customerService.create(any())).thenReturn(savedResponse());

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("ada@example.com"));
    }

    @Test
    void _05_ShouldReturn400_WhenEmailInvalid() throws Exception {
        CustomerRequest invalid = new CustomerRequest(
                "Ada", "Lovelace", "+1 202-555-0100", "not-an-email", "1 Analytical Engine Way");

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _06_ShouldReturn422_WhenEmailAlreadyUsed() throws Exception {
        when(customerService.create(any()))
                .thenThrow(new BusinessRuleException("Email ada@example.com is already in use"));

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void _07_ShouldReturn200_WhenUpdateRequestValid() throws Exception {
        when(customerService.update(eq(1L), any())).thenReturn(savedResponse());

        mockMvc.perform(put("/api/v1/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("ada@example.com"));
    }

    @Test
    void _08_ShouldReturn404_WhenCustomerMissingOnUpdate() throws Exception {
        when(customerService.update(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("Customer not found with id 99"));

        mockMvc.perform(put("/api/v1/customers/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound());
    }

    @Test
    void _09_ShouldReturn200_WhenDeleteSucceeds() throws Exception {
        mockMvc.perform(delete("/api/v1/customers/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void _10_ShouldReturn404_WhenCustomerMissingOnDelete() throws Exception {
        doThrow(new ResourceNotFoundException("Customer not found with id 99"))
                .when(customerService).delete(99L);

        mockMvc.perform(delete("/api/v1/customers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _11_ShouldReturn200_WhenListingOrdersOfExistingCustomer() throws Exception {
        ProductResponse product = new ProductResponse(
                1L, "Keyboard", new BigDecimal("50.00"), null, true, 0, 1L, "Electronics", List.of());
        OrderCustomerResponse customer = new OrderCustomerResponse(
                1L, "Ada", "Lovelace", "+1 202-555-0100", "ada@example.com", "1 Analytical Engine Way");
        OrderResponse order = new OrderResponse(1L, customer, product, 2,
                "ORD-TEST-0001", "PENDING", new BigDecimal("100.00"), List.of());
        PageResponse<OrderResponse> page = new PageResponse<>(List.of(order), 0, 20, 1, 1);
        when(customerService.findById(1L)).thenReturn(savedResponse());
        when(orderService.findAllByCustomerId(eq(1L), any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/customers/1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].product.product_name").value("Keyboard"));
    }

    @Test
    void _12_ShouldReturn404_WhenListingOrdersOfMissingCustomer() throws Exception {
        when(customerService.findById(99L)).thenThrow(new ResourceNotFoundException("Customer not found with id 99"));

        mockMvc.perform(get("/api/v1/customers/99/orders"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }
}
