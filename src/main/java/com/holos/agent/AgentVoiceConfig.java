package com.holos.agent;

import java.util.regex.Pattern;

/**
 * The three settings an agent author picks that {@code MarketSttTtsProviderSelector} does not:
 * which voice within the tenant's market-routed TTS provider, which language the agent speaks,
 * and which LLM drives it. All three are optional -- {@link #UNSET} means "use the platform
 * default for this tenant's market," exactly like a {@code null} {@code trafficPercentage} means
 * "split the remainder evenly." A version created without ever calling the voice/language/model
 * overloads gets {@link #UNSET} and behaves exactly as it did before this type existed.
 *
 * <p>{@code voiceId} and {@code llmModel} are validated only for shape (non-blank, bounded length)
 * — not against a hardcoded catalogue. Holos has no voice or model registry yet; a fixed allow-list
 * here would reject real choices the moment a provider adds one, which is worse than accepting a
 * value the runtime doesn't yet know how to use.
 */
public record AgentVoiceConfig(String voiceId, String languageCode, String llmModel) {

    public static final AgentVoiceConfig UNSET = new AgentVoiceConfig(null, null, null);

    private static final Pattern LANGUAGE_CODE = Pattern.compile("^[a-z]{2}(-[A-Z]{2})?$");

    public AgentVoiceConfig {
        voiceId = blankToNull(voiceId);
        languageCode = blankToNull(languageCode);
        llmModel = blankToNull(llmModel);

        if (voiceId != null && voiceId.length() > 120) {
            throw new IllegalArgumentException("voiceId must be at most 120 characters.");
        }
        if (llmModel != null && llmModel.length() > 80) {
            throw new IllegalArgumentException("llmModel must be at most 80 characters.");
        }
        if (languageCode != null && !LANGUAGE_CODE.matcher(languageCode).matches()) {
            throw new IllegalArgumentException(
                    "languageCode must look like \"en\" or \"en-US\" (ISO 639-1, optionally with an "
                            + "ISO 3166-1 region), got: " + languageCode);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
