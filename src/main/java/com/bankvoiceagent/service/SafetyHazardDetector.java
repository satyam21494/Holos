package com.bankvoiceagent.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Deterministic, keyword-based safety short-circuit. This must never depend on model output:
 * a life- or property-threatening report (gas leak, downed line, fire, medical emergency, self-harm)
 * has to be caught even if intent classification or the realtime model gets it wrong.
 * Scripted guidance text is a placeholder and should be replaced with locale-specific,
 * legally-reviewed emergency instructions before production use.
 */
@Component
public class SafetyHazardDetector {

    private static final List<HazardRule> RULES = List.of(
            new HazardRule(
                    SafetyHazardCategory.SELF_HARM,
                    List.of("kill myself", "want to die", "end my life", "hurt myself", "suicide"),
                    "Your safety matters. Please call your local emergency number or a crisis helpline right now. "
                            + "I am connecting you to a live specialist immediately."
            ),
            new HazardRule(
                    SafetyHazardCategory.MEDICAL_EMERGENCY,
                    List.of("not breathing", "chest pain", "heart attack", "stroke", "unconscious",
                            "unresponsive", "severe bleeding", "someone collapsed"),
                    "Please call your local emergency medical number right now. "
                            + "I am connecting you to a live specialist immediately."
            ),
            new HazardRule(
                    SafetyHazardCategory.FIRE,
                    List.of("on fire", "there is a fire", "house is burning", "smoke coming from", "explosion"),
                    "If there is an active fire, evacuate the area now and call your local fire emergency number. "
                            + "I am connecting you to a live specialist immediately."
            ),
            new HazardRule(
                    SafetyHazardCategory.GAS_LEAK,
                    List.of("smell gas", "gas leak", "gas smell", "smell of gas", "rotten egg smell"),
                    "If you smell gas, leave the area immediately, do not switch anything on or off, "
                            + "and do not use a phone or lighter inside. Call your gas emergency number now. "
                            + "I am connecting you to a live specialist immediately."
            ),
            new HazardRule(
                    SafetyHazardCategory.ELECTRICAL_HAZARD,
                    List.of("downed line", "downed wire", "downed power line", "live wire", "sparking wire",
                            "power line down", "power line in my yard", "exposed wire", "wire on the ground",
                            "electrocut"),
                    "Stay away from the downed or exposed wire and keep others away, and never touch anything "
                            + "that is in contact with it. Call your local emergency number if anyone is at risk. "
                            + "I am connecting you to a live specialist immediately."
            ),
            new HazardRule(
                    SafetyHazardCategory.WATER_EMERGENCY,
                    List.of("burst main", "water gushing", "pipe burst flooding", "flooding my house"),
                    "If flooding is putting anyone at risk, move to safety and shut off your main water valve "
                            + "if you can safely reach it. I am connecting you to a live specialist immediately."
            )
    );

    public Optional<SafetyHazardMatch> detect(String utterance) {
        String text = utterance == null ? "" : utterance.toLowerCase(Locale.ROOT);
        if (text.isBlank()) {
            return Optional.empty();
        }
        for (HazardRule rule : RULES) {
            for (String keyword : rule.keywords()) {
                if (text.contains(keyword)) {
                    return Optional.of(new SafetyHazardMatch(rule.category(), rule.scriptedGuidance()));
                }
            }
        }
        return Optional.empty();
    }

    private record HazardRule(SafetyHazardCategory category, List<String> keywords, String scriptedGuidance) {
    }
}
