package com.holos.otp;

import java.util.List;

public record OtpChallengeRequest(
        String subjectId,
        String sessionId,
        String purpose,
        String phoneNumber,
        String whatsappNumber,
        List<OtpChannel> channels
) { }
