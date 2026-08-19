package com.holos.agent;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Decides which of a tenant's `PRODUCTION` {@link AgentVersion}s serves one call — the Stage 2 A/B
 * routing gap: two `PRODUCTION` versions of the same {@link AgentDefinition} could already coexist
 * (no exclusivity check in {@link AgentVersion#promoteTo}), but nothing decided which one actually
 * ran, and {@code BankingVoiceAgentService.resolveSystemInstructions} just took whichever
 * {@code findByAgentDefinitionAndStatus} happened to return first — not a split, an accident of
 * query-result order.
 *
 * <p>Deterministic, not a coin flip — the same idiom {@code QaRunner.isSampledIn} already
 * established for percentage-based sampling, for the identical reason stated there: a call is
 * bucketed by hashing its own session id (stable per {@link String#hashCode()}), so the same call
 * always lands on the same version, and a config diff explains why, not a die roll a log line has
 * to reconstruct after the fact.
 *
 * <p>{@link AgentVersion#getTrafficPercentage()} is each version's explicit share; versions with no
 * explicit share split whatever percentage the explicit ones didn't claim, evenly (any remainder
 * from integer division goes to the earliest versions by id, so the shares always sum to exactly
 * 100 rather than silently dropping a percentage point). Versions are ordered by id before bucketing
 * so the same eligible set always produces the same ranges, independent of repository iteration
 * order.
 */
@Component
public class AgentVersionTrafficRouter {

    public Optional<AgentVersion> select(List<AgentVersion> eligible, String bucketKey) {
        if (eligible.isEmpty()) {
            return Optional.empty();
        }
        if (eligible.size() == 1) {
            return Optional.of(eligible.get(0));
        }

        List<AgentVersion> ordered = eligible.stream()
                .sorted(Comparator.comparing(AgentVersion::getVersionId))
                .toList();

        int explicitTotal = ordered.stream()
                .map(AgentVersion::getTrafficPercentage)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();
        long unsetCount = ordered.stream().filter(version -> version.getTrafficPercentage() == null).count();
        int remaining = Math.max(0, 100 - explicitTotal);
        int evenShare = unsetCount == 0 ? 0 : remaining / (int) unsetCount;
        int evenShareRemainder = unsetCount == 0 ? 0 : remaining % (int) unsetCount;

        int bucket = Math.floorMod(bucketKey == null ? 0 : bucketKey.hashCode(), 100);
        int cursor = 0;
        int unsetIndex = 0;
        for (AgentVersion version : ordered) {
            int share;
            if (version.getTrafficPercentage() != null) {
                share = version.getTrafficPercentage();
            } else {
                share = evenShare + (unsetIndex < evenShareRemainder ? 1 : 0);
                unsetIndex++;
            }
            cursor += share;
            if (bucket < cursor) {
                return Optional.of(version);
            }
        }
        // Explicit percentages summing to under 100 with no unset versions to absorb the rest
        // (e.g. two versions both explicitly set to 40%) — the last version by id is the most
        // defensible catch-all for "whatever wasn't otherwise claimed," rather than returning empty
        // and leaving the call with no version at all.
        return Optional.of(ordered.get(ordered.size() - 1));
    }
}
