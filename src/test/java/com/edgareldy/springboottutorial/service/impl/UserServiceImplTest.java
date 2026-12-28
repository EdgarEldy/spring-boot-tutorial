package com.edgareldy.springboottutorial.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springboottutorial.dto.auth.UserResponse;
import com.edgareldy.springboottutorial.dto.common.PageResponse;
import com.edgareldy.springboottutorial.dto.role.RoleResponse;
import com.edgareldy.springboottutorial.dto.user.UpdateProfileRequest;
import com.edgareldy.springboottutorial.dto.user.UpdateUserRolesRequest;
import com.edgareldy.springboottutorial.entity.Role;
import com.edgareldy.springboottutorial.entity.user.AppUser;
import com.edgareldy.springboottutorial.exception.BusinessRuleException;
import com.edgareldy.springboottutorial.exception.ResourceNotFoundException;
import com.edgareldy.springboottutorial.mapper.AppUserMapper;
import com.edgareldy.springboottutorial.repository.AppUserRepository;
import com.edgareldy.springboottutorial.repository.RoleRepository;
import com.edgareldy.springboottutorial.entity.token.PasswordResetTokenType;
import com.edgareldy.springboottutorial.service.ActivationTokenService;
import com.edgareldy.springboottutorial.service.EmailService;
import com.edgareldy.springboottutorial.service.PasswordResetTokenService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import com.edgareldy.springboottutorial.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Unit tests for {@link UserServiceImpl}, with all dependencies mocked.
 * Covers admin user management (findAll, findById, updateRoles, delete,
 * lock, unlock, updateProfile) and the three token-driven flows (activate,
 * forgotPassword, resetPassword).
 * <p>
 * Created edgar.muhamyangabo on 10/30/26
 * Author : edgar.muhamyangabo
 * Date : 10/30/26
 * Project : spring-boot-tutorial
 */
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private AppUserMapper appUserMapper;

    @Mock
    private ActivationTokenService activationTokenService;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UserServiceImpl userService;

    private AppUser appUser;
    private UserResponse userResponse;
    private Role userRole;

    @BeforeEach
    void setUp() {
        userRole = Role.builder().id(1L).roleName("USER").build();
        appUser = AppUser.builder()
                .id(1L).username("ada").email("ada@example.com").password("hashed")
                .enabled(false).build();
        appUser.getRoles().add(userRole);
        userResponse = new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", false, false,
                List.of(new RoleResponse(1L, "USER", List.of())));
    }

    @Test
    void _01_ShouldReturnPageOfUsers_WhenFindingAll() {
        PageRequest pageable = PageRequest.of(0, 20);
        when(appUserRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(appUser)));
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        PageResponse<UserResponse> result = userService.findAll(pageable);

        assertThat(result.content()).containsExactly(userResponse);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void _02_ShouldReturnUser_WhenFindingById() {
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        assertThat(userService.findById(1L)).isEqualTo(userResponse);
    }

    @Test
    void _03_ShouldThrowNotFound_WhenUserMissingOnFindById() {
        when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void _04_ShouldAddSeveralRoles_WhenAllExist() {
        Role adminRole = Role.builder().id(2L).roleName("ADMIN").build();
        Role managerRole = Role.builder().id(3L).roleName("MANAGER").build();
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(roleRepository.findAllById(Set.of(2L, 3L))).thenReturn(List.of(adminRole, managerRole));
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        assertThat(userService.updateRoles(1L, new UpdateUserRolesRequest(Set.of(2L, 3L), null)))
                .isEqualTo(userResponse);

        // existing userRole (id=1) must still be present alongside the newly added ones
        assertThat(appUser.getRoles()).containsExactlyInAnyOrder(userRole, adminRole, managerRole);
    }

    @Test
    void _04b_ShouldRemoveSeveralRoles_WhenUserHasThem() {
        Role adminRole = Role.builder().id(2L).roleName("ADMIN").build();
        appUser.getRoles().add(adminRole);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(roleRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(userRole, adminRole));
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        userService.updateRoles(1L, new UpdateUserRolesRequest(null, Set.of(1L, 2L)));

        assertThat(appUser.getRoles()).isEmpty();
    }

    @Test
    void _04c_ShouldAddAndRemoveInSameCall() {
        Role adminRole = Role.builder().id(2L).roleName("ADMIN").build();
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(roleRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(userRole, adminRole));
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        userService.updateRoles(1L, new UpdateUserRolesRequest(Set.of(2L), Set.of(1L)));

        assertThat(appUser.getRoles()).containsExactly(adminRole);
    }

    @Test
    void _05_ShouldBeNoOp_WhenAddingOwnedOrRemovingMissingRole() {
        Role adminRole = Role.builder().id(2L).roleName("ADMIN").build();
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(roleRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(userRole, adminRole));
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        userService.updateRoles(1L, new UpdateUserRolesRequest(Set.of(1L), Set.of(2L)));

        assertThat(appUser.getRoles()).containsExactly(userRole);
    }

    @Test
    void _05b_ShouldThrowNotFoundAndChangeNothing_WhenAnyRoleMissing() {
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(roleRepository.findAllById(Set.of(1L, 99L))).thenReturn(List.of(userRole));

        assertThatThrownBy(() -> userService.updateRoles(
                1L, new UpdateUserRolesRequest(Set.of(99L), Set.of(1L))))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("[99]");

        assertThat(appUser.getRoles()).containsExactly(userRole);
        verify(appUserRepository, never()).save(any());
    }

    @Test
    void _05c_ShouldThrowNotFound_WhenUpdatingRolesOfMissingUser() {
        when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateRoles(
                99L, new UpdateUserRolesRequest(Set.of(1L), null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(roleRepository, never()).findAllById(any());
    }

    @Test
    void _06_ShouldDeleteUser_WhenExists() {
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));

        userService.delete(1L);

        verify(appUserRepository).delete(appUser);
    }

    @Test
    void _07_ShouldThrowNotFound_WhenUserMissingOnDelete() {
        when(appUserRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(appUserRepository, never()).delete(any());
    }

    @Test
    void _08_ShouldEnableUser_WhenActivationOtpValid() {
        when(activationTokenService.validate("ada@example.com", "123456")).thenReturn(appUser);
        AppUser enabled = AppUser.builder()
                .id(1L).username("ada").email("ada@example.com").password("hashed")
                .enabled(true).roles(Set.of(userRole)).build();
        UserResponse enabledResponse = new UserResponse(1L, "Ada", "Lovelace", "ada", "ada@example.com", true, false,
                List.of(new RoleResponse(1L, "USER", List.of())));
        when(appUserRepository.save(appUser)).thenReturn(enabled);
        when(appUserMapper.toResponse(enabled)).thenReturn(enabledResponse);

        assertThat(userService.activate("ada@example.com", "123456")).isEqualTo(enabledResponse);
        assertThat(appUser.isEnabled()).isTrue();
    }

    @Test
    void _09_ShouldSendResetEmail_WhenEmailExists() {
        appUser.setEnabled(true);
        when(appUserRepository.findByEmailIgnoreCase("ada@example.com"))
                .thenReturn(Optional.of(appUser));
        when(passwordResetTokenService.generate(appUser, PasswordResetTokenType.LINK)).thenReturn("reset-token");

        userService.forgotPassword("ada@example.com");

        verify(emailService).sendPasswordResetEmail(eq(appUser), eq("reset-token"));
    }

    @Test
    void _10_ShouldDoNothing_WhenForgotPasswordEmailUnknown() {
        when(appUserRepository.findByEmailIgnoreCase("unknown@example.com"))
                .thenReturn(Optional.empty());

        userService.forgotPassword("unknown@example.com");

        verify(passwordResetTokenService, never()).generate(any(), any());
        verify(emailService, never()).sendPasswordResetEmail(any(), any());
    }

    @Test
    void _10b_ShouldSkipResetEmail_WhenAccountNotEnabled() {
        AppUser disabled = AppUser.builder()
                .id(2L).username("dis").email("dis@example.com").password("hashed")
                .enabled(false).accountLocked(false).roles(Set.of(userRole)).build();
        when(appUserRepository.findByEmailIgnoreCase("dis@example.com"))
                .thenReturn(Optional.of(disabled));

        userService.forgotPassword("dis@example.com");

        verify(passwordResetTokenService, never()).generate(any(), any());
        verify(emailService, never()).sendPasswordResetEmail(any(), any());
    }

    @Test
    void _10c_ShouldSkipResetEmail_WhenAccountLocked() {
        AppUser locked = AppUser.builder()
                .id(3L).username("lck").email("lck@example.com").password("hashed")
                .enabled(true).accountLocked(true).roles(Set.of(userRole)).build();
        when(appUserRepository.findByEmailIgnoreCase("lck@example.com"))
                .thenReturn(Optional.of(locked));

        userService.forgotPassword("lck@example.com");

        verify(passwordResetTokenService, never()).generate(any(), any());
        verify(emailService, never()).sendPasswordResetEmail(any(), any());
    }

    @Test
    void _09b_ShouldSendOtpEmail_WhenMobileResetRequested() {
        appUser.setEnabled(true);
        when(appUserRepository.findByEmailIgnoreCase("ada@example.com"))
                .thenReturn(Optional.of(appUser));
        when(passwordResetTokenService.canIssueOtp(appUser)).thenReturn(true);
        when(passwordResetTokenService.generate(appUser, PasswordResetTokenType.OTP)).thenReturn("654321");

        userService.forgotPasswordMobile("ada@example.com");

        verify(emailService).sendPasswordResetOtpEmail(eq(appUser), eq("654321"));
    }

    @Test
    void _09c_ShouldSkipOtpEmail_WhenAccountNotEnabledForMobile() {
        when(appUserRepository.findByEmailIgnoreCase("ada@example.com"))
                .thenReturn(Optional.of(appUser));

        userService.forgotPasswordMobile("ada@example.com");

        verify(passwordResetTokenService, never()).generate(any(), any());
        verify(emailService, never()).sendPasswordResetOtpEmail(any(), any());
    }

    @Test
    void _09d_ShouldDelegateToService_WhenVerifyOtpCalled() {
        userService.verifyPasswordResetOtp("ada@example.com", "654321");

        verify(passwordResetTokenService).verifyOtp("ada@example.com", "654321");
    }

    @Test
    void _09e_ShouldSkipOtpEmail_WhenAccountLockedForMobile() {
        AppUser locked = AppUser.builder()
                .id(3L).username("lck").email("lck@example.com").password("hashed")
                .enabled(true).accountLocked(true).roles(Set.of(userRole)).build();
        when(appUserRepository.findByEmailIgnoreCase("lck@example.com"))
                .thenReturn(Optional.of(locked));

        userService.forgotPasswordMobile("lck@example.com");

        verify(passwordResetTokenService, never()).generate(any(), any());
        verify(emailService, never()).sendPasswordResetOtpEmail(any(), any());
    }

    @Test
    void _11_ShouldReHashPassword_WhenResetTokenValid() {
        when(passwordResetTokenService.validateAndConsume("reset-tok")).thenReturn(appUser);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hashed");

        userService.resetPassword("reset-tok", "new-password");

        assertThat(appUser.getPassword()).isEqualTo("new-hashed");
        verify(appUserRepository).save(appUser);
        verify(refreshTokenService).deleteByUser(appUser);
    }

    @Test
    void _12_ShouldLockUser_WhenCallerIsNotTarget() {
        AppUser target = AppUser.builder()
                .id(2L).username("target").email("target@example.com").password("hashed")
                .enabled(true).roles(Set.of(userRole)).build();
        UserResponse lockedResponse = new UserResponse(2L, "Target", "User", "target", "target@example.com", true, true,
                List.of(new RoleResponse(1L, "USER", List.of())));
        when(appUserRepository.findById(2L)).thenReturn(Optional.of(target));
        when(appUserRepository.save(target)).thenReturn(target);
        when(appUserMapper.toResponse(target)).thenReturn(lockedResponse);

        UserResponse result = userService.lock(2L, "admin");

        assertThat(result).isEqualTo(lockedResponse);
        assertThat(target.isAccountLocked()).isTrue();
    }

    @Test
    void _13_ShouldThrowBusinessRule_WhenAdminLocksOwnAccount() {
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));

        assertThatThrownBy(() -> userService.lock(1L, "ada"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Admin cannot lock their own account");

        verify(appUserRepository, never()).save(any());
    }

    @Test
    void _14_ShouldUnlockUser_WhenCalled() {
        appUser.setAccountLocked(true);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        userService.unlock(1L);

        assertThat(appUser.isAccountLocked()).isFalse();
    }

    @Test
    void _15_ShouldUpdateUsername_WhenNewUsernameAvailable() {
        UpdateProfileRequest request = new UpdateProfileRequest("newname", null);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(appUserRepository.existsByUsername("newname")).thenReturn(false);
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        userService.updateProfile(1L, request);

        assertThat(appUser.getUsername()).isEqualTo("newname");
    }

    @Test
    void _16_ShouldThrowBusinessRule_WhenNewUsernameAlreadyUsed() {
        UpdateProfileRequest request = new UpdateProfileRequest("taken", null);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(appUserRepository.existsByUsername("taken")).thenReturn(true);

        assertThatThrownBy(() -> userService.updateProfile(1L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already in use");

        verify(appUserRepository, never()).save(any());
    }

    @Test
    void _17_ShouldUpdateEmail_WhenNewEmailAvailable() {
        UpdateProfileRequest request = new UpdateProfileRequest(null, "new@example.com");
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(appUser));
        when(appUserRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(appUserRepository.save(appUser)).thenReturn(appUser);
        when(appUserMapper.toResponse(appUser)).thenReturn(userResponse);

        userService.updateProfile(1L, request);

        assertThat(appUser.getEmail()).isEqualTo("new@example.com");
    }

    @Test
    void _18_ShouldSendNothing_WhenOtpIsThrottled() {
        appUser.setEnabled(true);
        when(appUserRepository.findByEmailIgnoreCase("ada@example.com")).thenReturn(Optional.of(appUser));
        when(passwordResetTokenService.canIssueOtp(appUser)).thenReturn(false);

        userService.forgotPasswordMobile("ada@example.com");

        verify(passwordResetTokenService, never()).generate(any(), any());
        verify(emailService, never()).sendPasswordResetOtpEmail(any(), any());
    }

    @Test
    void _19_ShouldSavePasswordAndRevokeSession_WhenOtpResetIsValid() {
        when(passwordResetTokenService.validateAndConsumeOtp("ada@example.com", "654321")).thenReturn(appUser);
        when(passwordEncoder.encode("NewPass1@")).thenReturn("new-hashed");

        userService.resetPasswordWithOtp("ada@example.com", "654321", "NewPass1@");

        assertThat(appUser.getPassword()).isEqualTo("new-hashed");
        verify(refreshTokenService).deleteByUser(appUser);
    }
}
