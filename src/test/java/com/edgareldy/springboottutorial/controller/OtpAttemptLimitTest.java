package com.edgareldy.springboottutorial.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.edgareldy.springboottutorial.dto.auth.RegisterRequest;
import com.edgareldy.springboottutorial.entity.user.AppUser;
import com.edgareldy.springboottutorial.exception.InvalidTokenException;
import com.edgareldy.springboottutorial.repository.ActivationTokenRepository;
import com.edgareldy.springboottutorial.repository.AppUserRepository;
import com.edgareldy.springboottutorial.repository.PasswordResetTokenRepository;
import com.edgareldy.springboottutorial.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Checks against a real database that wrong activation codes are counted even
 * though each failed call ends in an exception, and that the code is revoked.
 * <p>
 * Created edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-boot-tutorial
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(SecurityTestcontainersConfiguration.class)
class OtpAttemptLimitTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private ActivationTokenRepository activationTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Test
    void _01_ShouldRevokeActivationCode_WhenFiveGuessesAreWrong() throws Exception {
        String email = "attempts@example.com";
        RegisterRequest register = new RegisterRequest(
                "Ada", "Lovelace", "attempts", email, "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());
        Long userId = appUserRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
        String code = activationTokenRepository.findAll().stream()
                .filter(token -> token.getUser().getId().equals(userId))
                .findFirst().orElseThrow().getToken();
        String wrongCode = code.equals("000000") ? "111111" : "000000";

        for (int attempt = 0; attempt < 5; attempt++) {
            assertThatThrownBy(() -> userService.activate(email, wrongCode))
                    .isInstanceOf(InvalidTokenException.class);
        }

        assertThatThrownBy(() -> userService.activate(email, code))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void _02_ShouldBlockResetCode_WhenFiveGuessesAreWrong() throws Exception {
        String email = "reset-attempts@example.com";
        RegisterRequest register = new RegisterRequest(
                "Grace", "Hopper", "reset-attempts", email, "Password1@", "Password1@");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated());
        AppUser user = appUserRepository.findByEmailIgnoreCase(email).orElseThrow();
        user.setEnabled(true);
        appUserRepository.save(user);
        userService.forgotPasswordMobile(email);
        String code = pendingResetCode(user.getId());
        String wrongCode = code.equals("000000") ? "111111" : "000000";

        for (int attempt = 0; attempt < 5; attempt++) {
            assertThatThrownBy(() -> userService.resetPasswordWithOtp(email, wrongCode, "NewPass1@"))
                    .isInstanceOf(InvalidTokenException.class);
        }
        userService.forgotPasswordMobile(email);

        assertThat(pendingResetCode(user.getId())).isEqualTo(code);
        assertThatThrownBy(() -> userService.resetPasswordWithOtp(email, code, "NewPass1@"))
                .isInstanceOf(InvalidTokenException.class);
    }

    private String pendingResetCode(Long userId) {
        return passwordResetTokenRepository.findAll().stream()
                .filter(token -> token.getUser().getId().equals(userId))
                .findFirst().orElseThrow().getToken();
    }
}
