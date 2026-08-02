package com.legacyloop.auth.service;

import com.legacyloop.auth.enums.OtpPurpose;

public interface EmailService {

    void sendOtp(String to, String fullName, String code, OtpPurpose purpose);

    void sendAccountApproved(String to, String fullName);

    void sendPremiumActivated(String to, String fullName, java.time.Instant until);
}
