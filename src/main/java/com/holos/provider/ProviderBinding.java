package com.holos.provider;

import java.util.Map;

/**
 * Which concrete provider a tenant is bound to for one capability, plus whatever config that
 * provider needs. This is the Java-side counterpart of {@code ProviderBinding} in
 * {@code proto/media.proto} (see the rebuild plan) — for STT/TTS it is exactly what gets sent to the
 * Python media runtime in {@code StartSessionRequest}; for the Java-native ports (SMS, WhatsApp,
 * payments) it plays the same role without a wire contract.
 */
public record ProviderBinding(String provider, Map<String, String> config) {

    public ProviderBinding {
        config = config == null ? Map.of() : Map.copyOf(config);
    }

    public static ProviderBinding of(String provider) {
        return new ProviderBinding(provider, Map.of());
    }
}
