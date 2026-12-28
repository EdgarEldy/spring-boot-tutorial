package com.edgareldy.springboottutorial.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.edgareldy.springboottutorial.config.SecurityConfig;
import com.edgareldy.springboottutorial.dto.auth.AuthResponse;
import com.edgareldy.springboottutorial.dto.auth.LoginRequest;
import com.edgareldy.springboottutorial.dto.auth.RegisterRequest;
import com.edgareldy.springboottutorial.dto.auth.UserResponse;
import com.edgareldy.springboottutorial.entity.user.Role;
import com.edgareldy.springboottutorial.security.JwtAccessDeniedHandler;
import com.edgareldy.springboottutorial.security.JwtAuthenticationEntryPoint;
import com.edgareldy.springboottutorial.security.JwtService;
import com.edgareldy.springboottutorial.service.AuthService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * MockMvc integration tests for {@link AuthController}, with
 * {@link AuthService} mocked. Unlike every other controller test in this
 * project, security filters are left enabled ({@code SecurityConfig} is
 * explicitly imported): register/login must be reachable without
 * authentication and {@code /me} needs a real {@code SecurityContext} to
 * resolve its {@code @AuthenticationPrincipal}, none of which the disabled
 * filter chain used elsewhere would exercise.
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationEntryPoint.class, JwtAccessDeniedHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    // Unused directly: JwtAuthFilter/SecurityConfig need these to construct,
    // even though no request in this class carries a JWT.
    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    @org.springframework.beans.factory.annotation.Value("${jwt.secret}")
    private String jwtSecret;

    @Test
    void _01_ShouldReturn201_WhenRegisterRequestValid() throws Exception {
        UserResponse response = new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", Role.USER);
        when(authService.register(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Ada", "Lovelace", "ada", "ada@example.com", "Password1@", "Password1@"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value("ada"))
                .andExpect(jsonPath("$.data.first_name").value("Ada"))
                .andExpect(jsonPath("$.data.last_name").value("Lovelace"));
    }

    @Test
    void _02_ShouldReturn400_WhenPasswordFailsComplexityRules() throws Exception {
        // "simple" has no uppercase, no digit, no special char - rejected by @ValidPassword
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Ada", "Lovelace", "ada", "ada@example.com", "simple", "simple"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _03_ShouldReturn400_WhenFirstNameBlank() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("", "Lovelace", "ada", "ada@example.com", "Password1@", "Password1@"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _04_ShouldReturn200_WhenCredentialsValid() throws Exception {
        when(authService.login(any())).thenReturn(new AuthResponse("signed-token", "Bearer"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ada@example.com", "password123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.access_token").value("signed-token"))
                .andExpect(jsonPath("$.data.token_type").value("Bearer"));
    }

    @Test
    void _05_ShouldReturn401_WhenCredentialsInvalid() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ada@example.com", "wrong-password"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _08_ShouldReturn400_WhenLoginEmailInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("not-an-email", "password123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _06_ShouldReturnCallerProfile_WhenAuthenticated() throws Exception {
        when(authService.me("ada")).thenReturn(new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", Role.USER));

        mockMvc.perform(get("/api/v1/auth/me").with(user("ada").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("ada"));
    }

    @Test
    void _07_ShouldReturn401_WhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _09_ShouldReturnClaims_WhenAuthenticatedWithValidToken() throws Exception {
        when(jwtService.extractAllClaims(anyString())).thenReturn(Map.of("sub", "ada", "token_type", "access"));
        when(userDetailsService.loadUserByUsername("ada"))
                .thenReturn(org.springframework.security.core.userdetails.User
                        .withUsername("ada").password("hashed").roles("USER").build());
        // The resource server verifies the signature, so the header needs a real token.
        String token = io.jsonwebtoken.Jwts.builder()
                .subject("ada")
                .expiration(new java.util.Date(System.currentTimeMillis() + 60_000))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(jwtSecret.getBytes()))
                .compact();

        mockMvc.perform(get("/api/v1/auth/token-info")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sub").value("ada"))
                .andExpect(jsonPath("$.data.token_type").value("access"));
    }

    @Test
    void _10_ShouldReturn401_WhenTokenInfoCalledUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/token-info"))
                .andExpect(status().isUnauthorized());
    }
}
