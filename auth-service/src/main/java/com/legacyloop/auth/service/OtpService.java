package com.legacyloop.auth.service;

import com.legacyloop.auth.enums.OtpPurpose;

public interface OtpService {

    /** Generates, stores the hash and emails the code. Returns nothing - the code never leaves. */
    void generateAndSend(String email, String fullName, OtpPurpose purpose);

    /** Throws on wrong/expired/exhausted OTP; consumes it on success. */
    void verify(String email, String code, OtpPurpose purpose);
}
