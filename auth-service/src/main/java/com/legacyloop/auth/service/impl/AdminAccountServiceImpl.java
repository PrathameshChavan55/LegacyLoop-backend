package com.legacyloop.auth.service.impl;

import com.legacyloop.auth.constant.AuthConstants;
import com.legacyloop.auth.dto.request.AdminCreateUserRequest;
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
import com.legacyloop.auth.service.AdminAccountService;
import com.legacyloop.auth.service.AuditService;
import com.legacyloop.auth.service.TokenService;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.enums.UserStatus;
import com.legacyloop.common.exception.ConflictException;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ResourceNotFoundException;
import com.legacyloop.common.exception.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAccountServiceImpl implements AdminAccountService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BatchRepository batchRepository;
    private final InstitutionService institutionService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuditService auditService;
    private final AuthEventPublisher eventPublisher;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public UserResponse create(AdminCreateUserRequest request, Long actingUserId) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException(ErrorCode.EMAIL_ALREADY_EXISTS);
        }

        Role role = Role.from(request.role());
        if (role == null) {
            throw new ValidationException("That is not a role this platform recognises");
        }

        RoleEntity roleEntity = roleRepository.findByName(role)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "name", role));

        Long institutionId = institutionService.currentInstitutionId();
        String identifier = trimmedOrNull(request.studentIdentifier());
        Batch batch = null;

        if (role == Role.ROLE_STUDENT) {
            if (identifier == null) {
                throw new ValidationException("A student needs an identifier");
            }
            if (userRepository.existsByStudentIdentifierIgnoreCase(identifier)) {
                throw new ConflictException(ErrorCode.IDENTIFIER_ALREADY_REGISTERED);
            }
            String batchCode = trimmedOrNull(request.batchId());
            if (batchCode == null) {
                throw new ValidationException("A student needs a batch");
            }
            batch = batchRepository.findByInstitutionIdAndCodeIgnoreCase(institutionId, batchCode)
                    .orElseThrow(() -> new ValidationException(
                            "No batch is registered under the code '" + batchCode + "'"));
        }

        User user = User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .contactNumber(trimmedOrNull(request.contactNumber()))
                .headline(trimmedOrNull(request.headline()))
                // An administrator vouching for the account is the verification. No OTP,
                // no approval queue - otherwise creating a colleague's account would need
                // that colleague to complete a flow they never asked for.
                .status(UserStatus.ACTIVE)
                .emailVerified(true)
                .premium(false)
                .institutionId(institutionId)
                .studentIdentifier(identifier)
                .batchId(batch == null ? null : batch.getCode())
                .batchRefId(batch == null ? null : batch.getId())
                .graduationYear(role == Role.ROLE_ALUMNI ? request.graduationYear() : null)
                .companyName(role == Role.ROLE_ALUMNI ? trimmedOrNull(request.companyName()) : null)
                .designation(role == Role.ROLE_ALUMNI ? trimmedOrNull(request.designation()) : null)
                .failedLoginAttempts(0)
                .build();
        user.addRole(roleEntity);

        User saved = userRepository.save(user);

        auditService.record(actingUserId, AuthConstants.ACTION_REGISTER, "User",
                String.valueOf(saved.getId()), "created by admin, role=" + role);
        eventPublisher.publishUserRegistered(saved);
        eventPublisher.publishUserVerified(saved);

        log.info("Administrator {} created account {} with role {}", actingUserId, saved.getId(), role);
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, String newPassword, Long actingUserId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        // Whoever was signed in as this account should not stay signed in.
        tokenService.revokeAllForUser(userId);
        auditService.record(actingUserId, AuthConstants.ACTION_PASSWORD_RESET, "User",
                String.valueOf(userId), "reset by admin");
        log.info("Administrator {} reset the password for user {}", actingUserId, userId);
    }

    private String trimmedOrNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
