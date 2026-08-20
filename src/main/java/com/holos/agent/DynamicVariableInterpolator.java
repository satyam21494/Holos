package com.holos.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Substitutes {@code {{key}}} in a prompt with its default value from a version's own
 * {@code defaultDynamicVariablesJson} — the one place this actually takes effect today is
 * {@code BankingVoiceAgentService.resolveSystemInstructions}, for a {@code SINGLE_PROMPT}
 * {@code PRODUCTION} version.
 *
 * <p>Deliberately a small, dependency-free, stateless utility rather than a Spring-injected
 * service: {@code BankingVoiceAgentService} already has a 22-argument constructor and three direct
 * test call sites that build it manually — adding a new required dependency there for what is a
 * pure string transform would be a disproportionate blast radius for what this does. Its own
 * {@link ObjectMapper} instance is safe to construct directly for the same reason
 * {@code OpenAiPostCallExtractionPort} et al. construct their own {@link java.net.http.HttpClient}
 * directly: this class owns nothing that needs to be shared or mocked.
 *
 * <p>Only ever substitutes the <em>default</em> value — Holos has no mechanism today for a live
 * per-call value to override one (Retell's own variables can be overridden per-call by whatever
 * triggers the call; nothing in this codebase supplies that yet). A key with no default, or an
 * unparseable {@code variablesJson}, is left as the literal {@code {{key}}} text rather than
 * silently blanked — visible and debuggable, not a mystery gap in what the agent says.
 */
public final class DynamicVariableInterpolator {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.]+)\\s*}}");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private DynamicVariableInterpolator() {
    }

    public static String interpolate(String template, String variablesJson) {
        if (template == null || template.isEmpty() || variablesJson == null || variablesJson.isBlank()) {
            return template;
        }

        Map<String, String> variables;
        try {
            variables = OBJECT_MAPPER.readValue(variablesJson, Map.class);
        } catch (Exception malformed) {
            // A malformed stored value is this class's own problem to survive, not the caller's --
            // the prompt is still perfectly usable with its placeholders left literal.
            return template;
        }

        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String value = variables.get(matcher.group(1));
            matcher.appendReplacement(result, value != null ? Matcher.quoteReplacement(value) : matcher.group(0));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}
