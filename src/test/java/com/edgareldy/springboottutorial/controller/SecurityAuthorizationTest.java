package com.edgareldy.springboottutorial.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.edgareldy.springboottutorial.dto.auth.LoginRequest;
import com.edgareldy.springboottutorial.dto.auth.RegisterRequest;
import com.edgareldy.springboottutorial.dto.category.CategoryRequest;
import com.edgareldy.springboottutorial.dto.customer.CustomerRequest;
import com.edgareldy.springboottutorial.repository.AppUserRepository;
import com.edgareldy.springboottutorial.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * End to end authorization checks against the real
 * {@code SecurityFilterChain}, real controllers and services, and a real
 * PostgreSQL instance via Testcontainers: no mocks, so the rules actually
 * enforced by {@code SecurityConfig} are what gets exercised, not a
 * per-controller assumption about them. Mirrors the access table in the
 * README's feature/auth section (categories/products public read, ADMIN
 * write; customers ADMIN only; orders authenticated read, ADMIN write; auth endpoints
 * public except {@code /me}).
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SecurityTestcontainersConfiguration.class)
class SecurityAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository appUserRepository;

    private void enableUser(String username) {
        appUserRepository.findByUsername(username).ifPresent(u -> {
            u.setEnabled(true);
            appUserRepository.save(u);
        });
    }

    @Autowired
    private JwtService jwtService;

    @Test
    void _01_ShouldAllowAccess_WhenListingCategoriesAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk());
    }

    @Test
    void _02_ShouldReturn401_WhenCreatingCategoryAnonymously() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("Books"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _03_ShouldReturn403_WhenNonAdminCreatesCategory() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .with(user("ada").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("Books"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void _04_ShouldAllowAccess_WhenAdminCreatesCategory() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CategoryRequest("Books"))))
                .andExpect(status().isCreated());
    }

    @Test
    void _05_ShouldReturn401_WhenListingCustomersAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/customers")).andExpect(status().isUnauthorized());
    }

    @Test
    void _06_ShouldReturn403_WhenNonAdminListsCustomers() throws Exception {
        mockMvc.perform(get("/api/v1/customers").with(user("ada").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/customers/1").with(user("ada").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/customers/1/orders").with(user("ada").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void _07_ShouldReturn403_WhenNonAdminCreatesCustomer() throws Exception {
        CustomerRequest request = new CustomerRequest(
                "Ada", "Lovelace", "+1 202-555-0100", "ada@example.com", "1 Analytical Engine Way");

        mockMvc.perform(post("/api/v1/customers")
                        .with(user("ada").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void _08_ShouldAllowAccess_WhenAdminCreatesCustomer() throws Exception {
        CustomerRequest request = new CustomerRequest(
                "Grace", "Hopper", "+1 202-555-0101", "grace@example.com", "2 Compiler Street");

        mockMvc.perform(post("/api/v1/customers")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void _09_ShouldAllowAccess_WhenRegisteringAnonymously() throws Exception {
        RegisterRequest request = new RegisterRequest("Alan", "Turing", "turing", "turing@example.com", "Password1@", "Password1@");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void _10_ShouldReturn401_WhenCallingMeAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void _11_ShouldAllowAccess_WhenListingProductsAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/products")).andExpect(status().isOk());
    }

    @Test
    void _12_ShouldReturn401_WhenListingOrdersAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/orders")).andExpect(status().isUnauthorized());
    }

    @Test
    void _13_ShouldAllowAccess_WhenAuthenticatedUserListsOrders() throws Exception {
        mockMvc.perform(get("/api/v1/orders").with(user("ada").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void _14_ShouldAuthenticateSubsequentRequests_WhenLoginIssuesToken() throws Exception {
        RegisterRequest register = new RegisterRequest("Grace", "Hopper", "hopper", "hopper@example.com", "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        // Registration sets enabled=false pending activation. Enable the account
        // directly to simulate the activation step for this end-to-end JWT test.
        appUserRepository.findByUsername("hopper").ifPresent(u -> {
            u.setEnabled(true);
            appUserRepository.saveAndFlush(u);
        });

        LoginRequest login = new LoginRequest("hopper@example.com", "Password1@");
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("access_token").asText();

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void _15_ShouldReturn401_WhenListingUsersAnonymously() throws Exception {
        mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void _16_ShouldReturn403_WhenListingUsersAsNonAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/users").with(user("ada").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void _17_ShouldReturn200_WhenListingUsersAsAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/users").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void _18_ShouldReturn401_WhenPasswordIsWrong() throws Exception {
        RegisterRequest register = new RegisterRequest("Charles", "Babbage", "babbage", "babbage@example.com", "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        appUserRepository.findByUsername("babbage").ifPresent(u -> {
            u.setEnabled(true);
            appUserRepository.saveAndFlush(u);
        });

        LoginRequest wrongPassword = new LoginRequest("babbage@example.com", "not-the-password");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrongPassword)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _20_ShouldReturn401_WhenValidTokenBelongsToLockedAccount() throws Exception {
        RegisterRequest register = new RegisterRequest("Steve", "Wozniak", "wozniak", "wozniak@example.com", "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        appUserRepository.findByUsername("wozniak").ifPresent(u -> {
            u.setEnabled(true);
            appUserRepository.saveAndFlush(u);
        });

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("wozniak@example.com", "Password1@"))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("access_token").asText();

        // Account is now accessible with the token.
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // Lock the account directly.
        appUserRepository.findByUsername("wozniak").ifPresent(u -> {
            u.setAccountLocked(true);
            appUserRepository.saveAndFlush(u);
        });

        // The same token must no longer grant access once the account is locked.
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _19_ShouldReturn401_WhenTokenIsUsedAfterLogout() throws Exception {
        RegisterRequest register = new RegisterRequest("Ada", "Lovelace", "lovelace", "lovelace@example.com", "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        // Registration sets enabled=false pending activation. Enable the account
        // directly to simulate the activation step for this end-to-end JWT test.
        appUserRepository.findByUsername("lovelace").ifPresent(u -> {
            u.setEnabled(true);
            appUserRepository.saveAndFlush(u);
        });

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("lovelace@example.com", "Password1@"))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("data").path("access_token").asText();

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _30_ShouldReturn401_WhenRefreshTokenIsUsedAsAccessToken() throws Exception {
        RegisterRequest register = new RegisterRequest(
                "Hedy", "Lamarr", "lamarr", "lamarr@example.com", "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());

        enableUser("lamarr");

        String refreshToken = jwtService.generateRefreshToken("lamarr");

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + refreshToken))
                .andExpect(status().isUnauthorized());
    }
}
