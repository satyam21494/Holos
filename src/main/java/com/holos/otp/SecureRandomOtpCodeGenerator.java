package com.holos.otp;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class SecureRandomOtpCodeGenerator implements OtpCodeGenerator {
    private final SecureRandom random = new SecureRandom();
    @Override public String generate() { return "%06d".formatted(random.nextInt(1_000_000)); }
}
