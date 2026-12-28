package com.edgareldy.springboottutorial.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.edgareldy.springboottutorial.config.SecurityConfig;
import com.edgareldy.springboottutorial.dto.auth.ActivateAccountRequest;
import com.edgareldy.springboottutorial.dto.auth.AuthResponse;
import com.edgareldy.springboottutorial.dto.auth.ForgotPasswordRequest;
import com.edgareldy.springboottutorial.dto.auth.LoginRequest;
import com.edgareldy.springboottutorial.dto.auth.RegisterRequest;
import com.edgareldy.springboottutorial.dto.auth.ResetPasswordRequest;
import com.edgareldy.springboottutorial.dto.auth.UserResponse;
import com.edgareldy.springboottutorial.dto.role.RoleResponse;
import com.edgareldy.springboottutorial.exception.InvalidTokenException;
import com.edgareldy.springboottutorial.security.JwtAccessDeniedHandler;
import com.edgareldy.springboottutorial.security.JwtAuthenticationEntryPoint;
import com.edgareldy.springboottutorial.security.JwtService;
import com.edgareldy.springboottutorial.service.AuthService;
import com.edgareldy.springboottutorial.service.BlacklistedTokenService;
import com.edgareldy.springboottutorial.service.RefreshTokenService;
import com.edgareldy.springboottutorial.service.UserService;
import java.util.List;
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

    @MockitoBean
    private UserService userService;

    // Unused directly: JwtAuthFilter/SecurityConfig need these to construct,
    // even though no request in this class carries a JWT.
    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    // JwtAuthFilter also needs BlacklistedTokenService to construct.
    @MockitoBean
    private BlacklistedTokenService blacklistedTokenService;

    // AuthServiceImpl needs RefreshTokenService; mocked so the slice can construct.
    @MockitoBean
    private RefreshTokenService refreshTokenService;
    @org.springframework.beans.factory.annotation.Value("${jwt.secret}")
    private String jwtSecret;

    // The resource server verifies the signature, so the header needs a real token.
    private String signedToken() {
        when(userDetailsService.loadUserByUsername("ada"))
                .thenReturn(org.springframework.security.core.userdetails.User
                        .withUsername("ada").password("hashed").roles("USER").build());
        return io.jsonwebtoken.Jwts.builder()
                .subject("ada")
                .expiration(new java.util.Date(System.currentTimeMillis() + 60_000))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(jwtSecret.getBytes()))
                .compact();
    }

    @Test
    void _01_ShouldReturn201_WhenRegisterRequestValid() throws Exception {
        UserResponse response = new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", false, false,
                List.of(new RoleResponse(1L, "USER", List.of())));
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
        when(authService.login(any())).thenReturn(new AuthResponse("signed-token", "Bearer", "refresh-token", 3600L));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("ada@example.com", "password123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.access_token").value("signed-token"))
                .andExpect(jsonPath("$.data.token_type").value("Bearer"))
                .andExpect(jsonPath("$.data.expires_in").value(3600));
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
    void _19_ShouldReturn400_WhenLoginEmailInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("not-an-email", "password123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _06_ShouldReturnCallerProfile_WhenAuthenticated() throws Exception {
        when(authService.me("ada")).thenReturn(new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", true, false,
                List.of(new RoleResponse(1L, "USER", List.of()))));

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
    void _08_ShouldReturn200_WhenLogoutWithValidToken() throws Exception {
        String token = signedToken();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        verify(authService).logout(token);
    }

    @Test
    void _09_ShouldReturn401_WhenLogoutWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer signed-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _10_ShouldReturn200_WhenActivateOtpValid() throws Exception {
        UserResponse response = new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", true, false,
                List.of(new RoleResponse(1L, "USER", List.of())));
        when(userService.activate("ada@example.com", "123456")).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/activate-account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ActivateAccountRequest("ada@example.com", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(true));
    }

    @Test
    void _11_ShouldReturn200_WhenForgotPasswordRequestValid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ForgotPasswordRequest("ada@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(userService).forgotPassword("ada@example.com");
    }

    @Test
    void _12_ShouldReturn400_WhenForgotPasswordEmailInvalid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void _13_ShouldReturn200_WhenResetPasswordRequestValid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .param("token", "reset-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest("Password1@", "Password1@"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password reset successfully"));

        verify(userService).resetPassword("reset-token", "Password1@");
    }

    @Test
    void _13b_ShouldReturn400_WhenResetPasswordTokenInvalid() throws Exception {
        org.mockito.Mockito.doThrow(new InvalidTokenException("Invalid password reset token"))
                .when(userService).resetPassword("bad-token", "Password1@");

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .param("token", "bad-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest("Password1@", "Password1@"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void _14_ShouldReturn400_WhenResetPasswordNewPasswordFailsComplexity() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .param("token", "reset-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest("simple", "simple"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _15_ShouldReturn400_WhenResetPasswordConfirmDoesNotMatch() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .param("token", "reset-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest("Password1@", "Different1@"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void _16_ShouldReturnTokenClaims_WhenAuthenticatedWithValidToken() throws Exception {
        when(jwtService.extractAllClaims(anyString())).thenReturn(Map.of("sub", "ada", "token_type", "access"));
        String token = signedToken();

        mockMvc.perform(get("/api/v1/auth/token-info")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sub").value("ada"))
                .andExpect(jsonPath("$.data.token_type").value("access"));
    }

    @Test
    void _17_ShouldReturn401_WhenTokenInfoCalledUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/auth/token-info"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _18_ShouldReturn200_WhenRefreshTokenValid() throws Exception {
        when(authService.refresh("refresh-token"))
                .thenReturn(new AuthResponse("new-access-token", "Bearer", "new-refresh-token", 3600L));

        mockMvc.perform(post("/api/v1/auth/refresh-token")
                        .header("Authorization", "Bearer refresh-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.access_token").value("new-access-token"))
                .andExpect(jsonPath("$.data.refresh_token").value("new-refresh-token"))
                .andExpect(jsonPath("$.message").value("Token refreshed successfully"));
    }
}
