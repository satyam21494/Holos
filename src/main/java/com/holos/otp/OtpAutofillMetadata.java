package com.holos.otp;

public record OtpAutofillMetadata(
        boolean enabled,
        String autocomplete,
        String inputMode,
        String smsOrigin,
        String hint
) { }
