package com.legacyloop.auth.service.impl;

import com.legacyloop.auth.constant.AuthConstants;
import com.legacyloop.auth.dto.request.ChangePasswordRequest;
import com.legacyloop.auth.dto.request.UpdateProfileRequest;
import com.legacyloop.auth.dto.response.LoginHistoryResponse;
import com.legacyloop.auth.dto.response.UserResponse;
import com.legacyloop.auth.entity.User;
import com.legacyloop.auth.mapper.UserMapper;
import com.legacyloop.auth.publisher.AuthEventPublisher;
import com.legacyloop.auth.repository.LoginHistoryRepository;
import com.legacyloop.auth.repository.UserRepository;
import com.legacyloop.auth.service.AuditService;
import com.legacyloop.auth.service.EmailService;
import com.legacyloop.auth.service.TokenService;
import com.legacyloop.auth.service.UserService;
import com.legacyloop.common.constant.CacheConstants;
import com.legacyloop.common.dto.PageResponse;
import com.legacyloop.common.dto.UserSummaryDto;
import com.legacyloop.common.enums.Role;
import com.legacyloop.common.enums.UserStatus;
import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ErrorCode;
import com.legacyloop.common.exception.ResourceNotFoundException;
import com.legacyloop.common.security.SecurityContextUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final LoginHistoryRepository loginHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuditService auditService;
    private final TokenService tokenService;
    private final EmailService emailService;
    private final AuthEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long userId) {
        return userMapper.toResponse(loadUser(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrent() {
        return userMapper.toResponse(loadUser(SecurityContextUtil.requireUserId()));
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConstants.USER_SUMMARY, key = "#userId")
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        SecurityContextUtil.requireOwnerOrAdmin(userId);
        User user = loadUser(userId);

        // Partial update: only overwrite what was actually sent.
        if (StringUtils.hasText(request.fullName())) {
            user.setFullName(request.fullName().trim());
        }
        if (StringUtils.hasText(request.contactNumber())) {
            user.setContactNumber(request.contactNumber());
        }
        if (request.headline() != null) {
            user.setHeadline(request.headline());
        }
        if (request.avatarUrl() != null) {
            user.setAvatarUrl(request.avatarUrl());
        }
        if (request.companyName() != null) {
            user.setCompanyName(request.companyName());
        }
        if (request.designation() != null) {
            user.setDesignation(request.designation());
        }

        User saved = userRepository.save(user);
        auditService.record(userId, AuthConstants.ACTION_PROFILE_UPDATE, "User",
                String.valueOf(userId), null);
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SecurityContextUtil.requireOwnerOrAdmin(userId);
        User user = loadUser(userId);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS, "Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED,
                    "New password must differ from the current one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        tokenService.revokeAllForUser(userId);   // every other session dies
        auditService.record(userId, AuthConstants.ACTION_PASSWORD_CHANGE, "User",
                String.valueOf(userId), null);
        log.info("User {} changed password", userId);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LoginHistoryResponse> loginHistory(Long userId, Pageable pageable) {
        SecurityContextUtil.requireOwnerOrAdmin(userId);
        Page<LoginHistoryResponse> page = loginHistoryRepository
                .findByUserIdOrderByLoggedInAtDesc(userId, pageable)
                .map(userMapper::toResponse);
        return toPageResponse(page);
    }

    // ---------------- admin ----------------

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listPending(Pageable pageable) {
        Page<UserResponse> page = userRepository
                .findByStatus(UserStatus.PENDING_APPROVAL, pageable)
                .map(userMapper::toResponse);
        return toPageResponse(page);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listAll(String status, String role, Pageable pageable) {
        UserStatus userStatus = parseStatus(status);
        Role parsedRole = Role.from(role);

        Page<User> page;
        if (parsedRole != null && userStatus != null) {
            page = userRepository.findByRoleAndStatus(parsedRole, userStatus, pageable);
        } else if (userStatus != null) {
            page = userRepository.findByStatus(userStatus, pageable);
        } else {
            page = userRepository.findAll(pageable);
        }
        return toPageResponse(page.map(userMapper::toResponse));
    }

    private UserStatus parseStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return null;
        }
        try {
            return UserStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "Unknown status: " + status);
        }
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConstants.USER_SUMMARY, key = "#userId")
    public UserResponse approve(Long userId) {
        User user = loadUser(userId);
        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "User is already active");
        }
        if (!user.isEmailVerified()) {
            throw new BusinessException(ErrorCode.ACCOUNT_NOT_VERIFIED,
                    "User has not verified their email yet");
        }

        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);

        auditService.record(SecurityContextUtil.requireUserId(), AuthConstants.ACTION_USER_APPROVED,
                "User", String.valueOf(userId), null);
        emailService.sendAccountApproved(saved.getEmail(), saved.getFullName());
        eventPublisher.publishUserVerified(saved);
        log.info("User {} approved", userId);
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConstants.USER_SUMMARY, key = "#userId")
    public UserResponse suspend(Long userId, String reason) {
        User user = loadUser(userId);
        user.setStatus(UserStatus.SUSPENDED);
        User saved = userRepository.save(user);

        tokenService.revokeAllForUser(userId);   // kick them out immediately
        auditService.record(SecurityContextUtil.requireUserId(), AuthConstants.ACTION_USER_SUSPENDED,
                "User", String.valueOf(userId), reason);
        log.warn("User {} suspended: {}", userId, reason);
        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConstants.USER_SUMMARY, key = "#userId")
    public UserResponse reactivate(Long userId) {
        User user = loadUser(userId);
        user.setStatus(UserStatus.ACTIVE);
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        User saved = userRepository.save(user);

        auditService.record(SecurityContextUtil.requireUserId(), AuthConstants.ACTION_USER_REACTIVATED,
                "User", String.valueOf(userId), null);
        return userMapper.toResponse(saved);
    }

    // ---------------- internal ----------------

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = CacheConstants.USER_SUMMARY, key = "#userId", unless = "#result == null")
    public UserSummaryDto getSummary(Long userId) {
        return userRepository.findWithRolesById(userId)
                .map(userMapper::toSummary)
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserSummaryDto> getSummaries(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return List.of();
        }
        // One query for the whole page - this is the anti-N+1 endpoint the other services use.
        return userRepository.findByIdIn(userIds).stream()
                .map(userMapper::toSummary)
                .toList();
    }

    @Override
    @Transactional
    @CacheEvict(value = CacheConstants.USER_SUMMARY, key = "#userId")
    public void applyPremium(Long userId, boolean premium, Instant premiumUntil) {
        User user = loadUser(userId);
        user.setPremium(premium);
        user.setPremiumUntil(premium ? premiumUntil : null);
        userRepository.save(user);

        auditService.record(userId,
                premium ? AuthConstants.ACTION_PREMIUM_GRANTED : AuthConstants.ACTION_PREMIUM_REVOKED,
                "User", String.valueOf(userId), "until=" + premiumUntil);
        eventPublisher.publishPremiumChanged(user);

        if (premium) {
            emailService.sendPremiumActivated(user.getEmail(), user.getFullName(), premiumUntil);
        }
        log.info("Premium for user {} set to {} until {}", userId, premium, premiumUntil);
    }

    private User loadUser(Long userId) {
        return userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    private <T> PageResponse<T> toPageResponse(Page<T> page) {
        return PageResponse.of(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements());
    }
}
