package com.edgareldy.springboottutorial.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springboottutorial.dto.auth.AuthResponse;
import com.edgareldy.springboottutorial.dto.auth.LoginRequest;
import com.edgareldy.springboottutorial.dto.auth.RegisterRequest;
import com.edgareldy.springboottutorial.dto.auth.UserResponse;
import com.edgareldy.springboottutorial.entity.user.AppUser;
import com.edgareldy.springboottutorial.entity.user.Role;
import com.edgareldy.springboottutorial.exception.ResourceNotFoundException;
import com.edgareldy.springboottutorial.mapper.AppUserMapper;
import com.edgareldy.springboottutorial.repository.AppUserRepository;
import com.edgareldy.springboottutorial.security.JwtService;
import com.edgareldy.springboottutorial.entity.token.RefreshToken;
import com.edgareldy.springboottutorial.service.ActivationTokenService;
import com.edgareldy.springboottutorial.service.BlacklistedTokenService;
import com.edgareldy.springboottutorial.service.EmailService;
import com.edgareldy.springboottutorial.service.RefreshTokenService;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests for {@link AuthServiceImpl}, with {@link AppUserRepository},
 * {@link AppUserMapper}, {@link PasswordEncoder}, {@link AuthenticationManager},
 * {@link JwtService}, and {@link BlacklistedTokenService} mocked.
 * <p>
 * Created edgar.muhamyangabo on 7/8/26
 * Author : edgar.muhamyangabo
 * Date : 7/8/26
 * Project : spring-boot-tutorial
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private AppUserMapper appUserMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private BlacklistedTokenService blacklistedTokenService;

    @Mock
    private ActivationTokenService activationTokenService;

    @Mock
    private EmailService emailService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthServiceImpl authService;

    private AppUser appUser;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        appUser = AppUser.builder()
                .id(1L).firstName("Ada").lastName("Lovelace")
                .username("ada").email("ada@example.com").password("hashed").role(Role.USER).build();
        userResponse = new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", Role.USER);
    }

    @Test
    void _01_ShouldSaveUserWithEncodedPasswordAndDefaultRole_WhenRegistering() {
        RegisterRequest request = new RegisterRequest(
                "Ada", "Lovelace", "ada", "ada@example.com", "Password1@", "Password1@");
        when(passwordEncoder.encode("Password1@")).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class))).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);
        when(activationTokenService.generate(appUser)).thenReturn("activation-tok");

        assertThat(authService.register(request)).isEqualTo(userResponse);

        ArgumentCaptor<AppUser> savedUserCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(savedUserCaptor.capture());
        assertThat(savedUserCaptor.getValue().getFirstName()).isEqualTo("Ada");
        assertThat(savedUserCaptor.getValue().getLastName()).isEqualTo("Lovelace");
        assertThat(savedUserCaptor.getValue().getPassword()).isEqualTo("hashed");
        assertThat(savedUserCaptor.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(savedUserCaptor.getValue().isEnabled()).isFalse();
        verify(emailService).sendActivationEmail(appUser, "activation-tok");
    }

    @Test
    void _04_ShouldReturnToken_WhenCredentialsValid() {
        LoginRequest request = new LoginRequest("ada@example.com", "password123");
        RefreshToken fakeRefreshToken = RefreshToken.builder()
                .token("refresh-token").build();
        when(appUserRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(appUser));
        when(jwtService.generateToken("ada")).thenReturn("signed-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);
        when(refreshTokenService.generate(appUser)).thenReturn(fakeRefreshToken);

        AuthResponse response = authService.login(request);

        assertThat(response).isEqualTo(new AuthResponse("signed-token", "Bearer", "refresh-token", 3600L));
        verify(authenticationManager).authenticate(new UsernamePasswordAuthenticationToken("ada", "password123"));
        verify(refreshTokenService).generate(appUser);
    }

    @Test
    void _05_ShouldThrowAuthenticationException_WhenCredentialsInvalid() {
        LoginRequest request = new LoginRequest("ada@example.com", "wrong-password");
        when(appUserRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(appUser));
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void _08_ShouldThrowBadCredentials_WhenEmailNotFound() {
        LoginRequest request = new LoginRequest("unknown@example.com", "password123");
        when(appUserRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        verify(authenticationManager, never()).authenticate(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void _06_ShouldReturnProfile_WhenUserExists() {
        when(appUserRepository.findByUsername("ada")).thenReturn(Optional.of(appUser));
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        assertThat(authService.me("ada")).isEqualTo(userResponse);
    }

    @Test
    void _07_ShouldThrowNotFound_WhenUserMissing() {
        when(appUserRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.me("unknown"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void _10_ShouldRefuseRefresh_WhenAccountIsDisabled() {
        appUser.setEnabled(false);
        when(refreshTokenService.validate("refresh-token"))
                .thenReturn(RefreshToken.builder().user(appUser).token("refresh-token").build());

        assertThatThrownBy(() -> authService.refresh("refresh-token"))
                .isInstanceOf(DisabledException.class);

        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void _08_ShouldBlacklistTokenAndDeleteRefreshToken_WhenLogoutCalled() {
        String rawToken = "signed-token";
        String jti = "jti-123";
        Instant expiresAt = Instant.now().plusSeconds(3600);
        when(jwtService.extractJti(rawToken)).thenReturn(jti);
        when(jwtService.extractUsername(rawToken)).thenReturn("ada");
        when(jwtService.extractExpiration(rawToken)).thenReturn(expiresAt);
        when(appUserRepository.findByUsername("ada")).thenReturn(Optional.of(appUser));

        authService.logout(rawToken);

        verify(blacklistedTokenService).blacklist(appUser, rawToken, jti, expiresAt);
        verify(refreshTokenService).deleteByUser(appUser);
    }

    @Test
    void _09_ShouldThrowNotFound_WhenLogoutCalledForUnknownUser() {
        String rawToken = "signed-token";
        when(jwtService.extractJti(rawToken)).thenReturn("jti-123");
        when(jwtService.extractUsername(rawToken)).thenReturn("ghost");
        when(jwtService.extractExpiration(rawToken)).thenReturn(Instant.now().plusSeconds(3600));
        when(appUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.logout(rawToken))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(blacklistedTokenService, never()).blacklist(any(), any(), any(), any());
    }
}
