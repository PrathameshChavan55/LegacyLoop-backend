package com.legacyloop.auth.service.impl;

import com.legacyloop.auth.constant.AuthConstants;
import com.legacyloop.auth.entity.Otp;
import com.legacyloop.auth.enums.OtpPurpose;
import com.legacyloop.auth.repository.OtpRepository;
import com.legacyloop.auth.service.EmailService;
import com.legacyloop.auth.service.OtpService;
import com.legacyloop.auth.util.HashUtil;
import com.legacyloop.common.constant.AppConstants;
import com.legacyloop.common.exception.BusinessException;
import com.legacyloop.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpServiceImpl implements OtpService {

    private final OtpRepository otpRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public void generateAndSend(String email, String fullName, OtpPurpose purpose) {
        long recent = otpRepository.countRecent(email,
                Instant.now().minus(AuthConstants.OTP_RESEND_WINDOW));
        if (recent >= AuthConstants.MAX_OTP_REQUESTS_PER_HOUR) {
            throw new BusinessException(ErrorCode.OTP_ATTEMPTS_EXCEEDED,
                    "Too many OTP requests. Try again in an hour.");
        }

        // Only one live code per email+purpose.
        otpRepository.consumeAllFor(email, purpose, Instant.now());

        String code = HashUtil.numericOtp(AppConstants.OTP_LENGTH);
        Otp otp = Otp.builder()
                .email(email)
                .codeHash(HashUtil.sha256(code))
                .purpose(purpose)
                .expiresAt(Instant.now().plusSeconds(AppConstants.OTP_VALIDITY_MINUTES * 60L))
                .attempts(0)
                .createdAt(Instant.now())
                .build();
        otpRepository.save(otp);

        // The plain code exists only here and in the email - never in a log, never in the DB.
        emailService.sendOtp(email, fullName, code, purpose);
        log.info("Issued {} OTP for {}", purpose, maskEmail(email));
    }

    @Override
    @Transactional
    public void verify(String email, String code, OtpPurpose purpose) {
        Otp otp = otpRepository.findLatestActive(email, purpose)
                .orElseThrow(() -> new BusinessException(ErrorCode.OTP_INVALID));

        if (otp.isExpired()) {
            throw new BusinessException(ErrorCode.OTP_EXPIRED);
        }
        if (otp.getAttempts() >= AppConstants.OTP_MAX_ATTEMPTS) {
            throw new BusinessException(ErrorCode.OTP_ATTEMPTS_EXCEEDED);
        }

        if (!HashUtil.matches(code, otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.save(otp);
            log.warn("Wrong OTP for {} ({} attempts)", maskEmail(email), otp.getAttempts());
            throw new BusinessException(ErrorCode.OTP_INVALID);
        }

        otp.setConsumedAt(Instant.now());
        otpRepository.save(otp);
    }

    /** Emails are PII; logs get a masked version. */
    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
