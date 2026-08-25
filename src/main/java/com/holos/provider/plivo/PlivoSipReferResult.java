package com.holos.provider.plivo;

public record PlivoSipReferResult(boolean accepted, String reference, String message) {
    public static PlivoSipReferResult accepted(String reference) { return new PlivoSipReferResult(true, reference, "SIP transfer requested."); }
    public static PlivoSipReferResult rejected(String message) { return new PlivoSipReferResult(false, null, message); }
}
