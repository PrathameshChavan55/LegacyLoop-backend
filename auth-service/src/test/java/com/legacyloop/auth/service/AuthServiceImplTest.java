package com.legacyloop.auth.service;

import com.legacyloop.auth.dto.request.LoginRequest;
import com.legacyloop.auth.dto.request.RegisterRequest;
import com.legacyloop.auth.dto.response.UserResponse;
import com.legacyloop.auth.entity.RoleEntity;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.institution.entity.Batch;
import com.legacyloop.auth.institution.repository.BatchRepository;
import com.legacyloop.auth.institution.service.InstitutionService;
import com.legacyloop.auth.mapper.UserMapper;
import com.legacyloop.auth.publisher.AuthEventPublisher;
import com.legacyloop.auth.repository.RoleRepository;
import com.legacyloop.auth.repository.UserRepository;
import com.legacyloop.auth.security.JwtTokenProvider;
import com.legacyloop.auth.service.impl.AuthServiceImpl;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.enums.UserStatus;
import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ConflictException;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ForbiddenException;
import com.legacyloop.common.exception.UnauthorizedException;
import com.legacyloop.common.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private BatchRepository batchRepository;
    @Mock private InstitutionService institutionService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private TokenService tokenService;
    @Mock private OtpService otpService;
    @Mock private AuditService auditService;
    @Mock private AuthEventPublisher eventPublisher;
    @Mock private UserMapper userMapper;

    @InjectMocks private AuthServiceImpl authService;

    private RoleEntity studentRole;

    @BeforeEach
    void setUp() {
        studentRole = RoleEntity.builder().id(1L).name(Role.ROLE_STUDENT).permissions(Set.of()).build();
        when(roleRepository.findByName(any())).thenReturn(Optional.of(studentRole));
        when(institutionService.currentInstitutionId()).thenReturn(1L);
        when(batchRepository.findByInstitutionIdAndCodeIgnoreCase(any(), anyString()))
                .thenReturn(Optional.of(openBatch()));
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$12$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(42L);
            return user;
        });
        when(userMapper.toResponse(any(User.class))).thenReturn(mock());
    }

    private UserResponse mock() {
        return new UserResponse(42L, "s@x.in", "Student", null, "PENDING_VERIFICATION",
                false, false, null,
                "260240320116", "260240320116", 1L, "DAC-2026", 7L,
                null, null, null, null, null,
                Set.of("ROLE_STUDENT"), null, null);
    }

    private RegisterRequest studentRequest() {
        return new RegisterRequest("Student@example.org", "Legacy@2026", "Student One", "9876543210",
                "STUDENT", "260240320116", "DAC-2026", null, null, null);
    }

    @Test
    @DisplayName("registering a student stores the account and triggers an OTP")
    void registersStudent() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByStudentIdentifierIgnoreCase(anyString())).thenReturn(false);

        authService.register(studentRequest());

        verify(otpService).generateAndSend(anyString(), anyString(), any());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());

        // The batch code has to resolve to a real row and land on BOTH columns. Writing the
        // code without the reference is exactly the bug that left batch_ref_id always null.
        assertThat(saved.getValue().getBatchId()).isEqualTo("DAC-2026");
        assertThat(saved.getValue().getBatchRefId()).isEqualTo(7L);
        assertThat(saved.getValue().getInstitutionId()).isEqualTo(1L);
        assertThat(saved.getValue().getStudentIdentifier()).isEqualTo("260240320116");
    }

    @Test
    @DisplayName("a batch code that names nothing is rejected before anything is saved")
    void rejectsUnknownBatch() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByStudentIdentifierIgnoreCase(anyString())).thenReturn(false);
        when(batchRepository.findByInstitutionIdAndCodeIgnoreCase(any(), anyString()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.register(studentRequest()))
                .isInstanceOf(ValidationException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("a closed batch is rejected with its own message, not a generic one")
    void rejectsClosedBatch() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.existsByStudentIdentifierIgnoreCase(anyString())).thenReturn(false);
        Batch closed = openBatch();
        closed.setActive(false);
        when(batchRepository.findByInstitutionIdAndCodeIgnoreCase(any(), anyString()))
                .thenReturn(Optional.of(closed));

        assertThatThrownBy(() -> authService.register(studentRequest()))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("closed");
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("a duplicate email is a conflict, not a 500")
    void rejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(studentRequest()))
                .isInstanceOf(ConflictException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("a student without an identifier is rejected before anything is saved (REQ-1.2)")
    void rejectsStudentWithoutIdentifier() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        RegisterRequest noIdentifier = new RegisterRequest("s@example.org", "Legacy@2026", "Student One",
                "9876543210", "STUDENT", null, null, null, null, null);

        assertThatThrownBy(() -> authService.register(noIdentifier))
                .isInstanceOf(ValidationException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("nobody can self-register as a placement head or admin")
    void rejectsPrivilegedSelfRegistration() {
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenReturn(false);
        RegisterRequest escalation = new RegisterRequest("x@example.org", "Legacy@2026", "Sneaky",
                "9876543210", "ROLE_PLATFORM_ADMIN", null, null, null, null, null);

        assertThatThrownBy(() -> authService.register(escalation))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("an unknown email fails with the same error as a wrong password")
    void doesNotLeakWhetherAnEmailExists() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost@example.org", "Legacy@2026"),
                "127.0.0.1", "junit"))
                .isInstanceOf(UnauthorizedException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    @DisplayName("a wrong password increments the failed-attempt counter")
    void countsFailedAttempts() {
        User user = activeUser();
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("s@example.org", "wrong"),
                "127.0.0.1", "junit"))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
    }

    @Test
    @DisplayName("five failed attempts lock the account")
    void locksAfterFiveFailures() {
        User user = activeUser();
        user.setFailedLoginAttempts(4);
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("s@example.org", "wrong"),
                "127.0.0.1", "junit"))
                .isInstanceOf(UnauthorizedException.class);

        assertThat(user.isLocked()).isTrue();
    }

    @Test
    @DisplayName("an alumni awaiting approval cannot log in (REQ-1.3)")
    void blocksPendingApproval() {
        User user = activeUser();
        user.setStatus(UserStatus.PENDING_APPROVAL);
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("a@example.org", "Legacy@2026"),
                "127.0.0.1", "junit"))
                .isInstanceOf(ForbiddenException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.ACCOUNT_PENDING_APPROVAL);
    }

    @Test
    @DisplayName("forgot-password stays silent about unknown emails")
    void forgotPasswordDoesNotEnumerate() {
        when(userRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());

        authService.forgotPassword(new com.legacyloop.auth.dto.request.ForgotPasswordRequest("ghost@example.org"));

        verify(otpService, never()).generateAndSend(anyString(), anyString(), any());
    }

    private Batch openBatch() {
        return Batch.builder().id(7L).code("DAC-2026").label("DAC 2026").active(true).build();
    }

    private User activeUser() {
        User user = User.builder()
                .id(42L)
                .email("s@example.org")
                .passwordHash("$2a$12$encoded")
                .fullName("Student One")
                .status(UserStatus.ACTIVE)
                .emailVerified(true)
                .failedLoginAttempts(0)
                .build();
        user.addRole(studentRole);
        return user;
    }
}
