package com.holos.vibe;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Credential-free baseline for Vibe Studio. It is intentionally conservative: it matches the
 * author's plain-language objective to one of the workflows the tenant can already run. This makes
 * the studio usable locally while retaining the exact same governance boundary as an LLM provider.
 */
@Component
@ConditionalOnProperty(name = "agent.vibe-studio.provider", havingValue = "deterministic", matchIfMissing = true)
public class DeterministicVibeFlowGenerator implements VibeFlowGenerator {

    private static final Map<String, Set<String>> TERMS = terms();

    @Override
    public VibeFlowDecision generate(VibeFlowGenerationInput input) {
        if (input.availableWorkflows().isEmpty()) {
            throw new VibeFlowGenerationUnavailableException(
                    "This industry has no registered workflows available for Vibe Studio.");
        }
        String intent = normalize(input.objective() + " " + nullToEmpty(input.context()));
        VibeWorkflowCapability selected = input.availableWorkflows().stream()
                .max(Comparator.comparingInt((VibeWorkflowCapability capability) -> score(capability, intent))
                        .thenComparing(VibeWorkflowCapability::workflowKey, Comparator.reverseOrder()))
                .orElseThrow();

        String displayName = selected.workflowKey().replace('_', ' ');
        List<String> notes = new java.util.ArrayList<>();
        notes.add("The draft routes through the registered " + selected.workflowKey() + " workflow.");
        if (selected.requiredAuthLevel() != null && selected.requiredAuthLevel().ordinal() > 0) {
            notes.add("The workflow keeps its required " + selected.requiredAuthLevel() + " authentication gate.");
        }
        if (selected.requiresConfirmation()) {
            notes.add("A caller confirmation remains required before any side effect.");
        }
        notes.add(input.selectedToolBindings().isEmpty()
                ? "No additional tools were attached automatically."
                : "Only the " + input.selectedToolBindings().size() + " tool(s) selected by the author will be bound.");
        notes.add("Generation creates a reviewable draft only; staging and production require separate approval.");
        return new VibeFlowDecision(
                selected.workflowKey(),
                titleCase(displayName) + " flow",
                "Routes the stated outcome through the existing " + displayName + " governed workflow.",
                List.copyOf(notes)
        );
    }

    @Override
    public String providerName() {
        return "deterministic";
    }

    private int score(VibeWorkflowCapability capability, String intent) {
        String key = capability.workflowKey();
        int score = 0;
        for (String term : TERMS.getOrDefault(key, Set.of())) {
            if (intent.contains(term)) {
                score += term.contains(" ") ? 8 : 3;
            }
        }
        for (String token : key.replace('_', ' ').split("\\s+")) {
            if (token.length() > 2 && intent.contains(token)) {
                score++;
            }
        }
        return score;
    }

    private static String normalize(String value) {
        return nullToEmpty(value).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ");
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String titleCase(String value) {
        StringBuilder result = new StringBuilder();
        for (String word : value.split("\\s+")) {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    private static Map<String, Set<String>> terms() {
        Map<String, Set<String>> terms = new LinkedHashMap<>();
        terms.put("meter_reading_submission", Set.of("meter", "reading", "usage"));
        terms.put("outage_report", Set.of("outage", "power out", "blackout", "electricity"));
        terms.put("outage_status_by_address", Set.of("outage status", "restoration", "when power"));
        terms.put("billing_inquiry", Set.of("bill", "billing", "invoice", "charge"));
        terms.put("claim_intake", Set.of("claim", "accident", "damage", "file claim"));
        terms.put("claim_status", Set.of("claim status", "claim update", "claim progress"));
        terms.put("order_status", Set.of("order", "delivery", "shipment", "tracking"));
        terms.put("return_request", Set.of("return", "refund", "exchange"));
        terms.put("network_issue_report", Set.of("network", "internet", "wifi", "fault"));
        terms.put("prescription_refill_request", Set.of("prescription", "refill", "medicine", "medication"));
        terms.put("appointment_booking", Set.of("appointment", "booking", "schedule", "reservation"));
        terms.put("balance_inquiry", Set.of("balance", "account balance"));
        terms.put("block_card", Set.of("card", "lost card", "stolen card", "block"));
        terms.put("loan_missed_payment_inquiry", Set.of("loan", "emi", "payment", "installment"));
        return Map.copyOf(terms);
    }
}
