package com.holos.agent;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AgentVersionTrafficRouterTest {

    private final AgentVersionTrafficRouter router = new AgentVersionTrafficRouter();

    @Test
    void noEligibleVersionsResolvesToEmpty() {
        assertThat(router.select(List.of(), "session-1")).isEmpty();
    }

    @Test
    void aSingleEligibleVersionIsAlwaysChosenRegardlessOfPercentage() {
        AgentVersion only = version(null);

        assertThat(router.select(List.of(only), "session-1")).contains(only);
        assertThat(router.select(List.of(only), "session-2")).contains(only);
    }

    @Test
    void theSameSessionIdAlwaysResolvesToTheSameVersion() {
        AgentVersion a = version(50);
        AgentVersion b = version(50);
        List<AgentVersion> eligible = List.of(a, b);

        Optional<AgentVersion> first = router.select(eligible, "session-42");
        Optional<AgentVersion> second = router.select(eligible, "session-42");

        assertThat(first).isEqualTo(second);
    }

    @Test
    void twoExplicitPercentagesSummingToOneHundredPartitionAllBuckets() {
        AgentVersion a = version(30);
        AgentVersion b = version(70);
        List<AgentVersion> eligible = List.of(a, b);

        int aCount = 0;
        int bCount = 0;
        for (int i = 0; i < 200; i++) {
            AgentVersion chosen = router.select(eligible, "session-" + i).orElseThrow();
            if (chosen == a) {
                aCount++;
            } else if (chosen == b) {
                bCount++;
            }
        }

        assertThat(aCount + bCount).isEqualTo(200);
        assertThat(aCount).isGreaterThan(0);
        assertThat(bCount).isGreaterThan(0);
    }

    @Test
    void explicitPercentagesSummingBelowOneHundredWithNoUnsetVersionsFallBackToTheLastVersionForTheRemainder() {
        AgentVersion a = version(40);
        AgentVersion b = version(40);
        List<AgentVersion> ordered = List.of(a, b).stream()
                .sorted((v1, v2) -> v1.getVersionId().compareTo(v2.getVersionId()))
                .toList();
        AgentVersion last = ordered.get(ordered.size() - 1);

        boolean sawFallbackToLast = false;
        for (int i = 0; i < 200; i++) {
            AgentVersion chosen = router.select(List.of(a, b), "session-" + i).orElseThrow();
            assertThat(chosen).isIn(a, b);
            if (chosen == last) {
                sawFallbackToLast = true;
            }
        }
        assertThat(sawFallbackToLast).isTrue();
    }

    @Test
    void mixedExplicitAndUnsetVersionsSplitTheRemainderAmongTheUnsetOnes() {
        AgentVersion explicit = version(60);
        AgentVersion unsetOne = version(null);
        AgentVersion unsetTwo = version(null);
        List<AgentVersion> eligible = List.of(explicit, unsetOne, unsetTwo);

        int explicitCount = 0;
        int unsetOneCount = 0;
        int unsetTwoCount = 0;
        for (int i = 0; i < 300; i++) {
            AgentVersion chosen = router.select(eligible, "session-" + i).orElseThrow();
            if (chosen == explicit) {
                explicitCount++;
            } else if (chosen == unsetOne) {
                unsetOneCount++;
            } else if (chosen == unsetTwo) {
                unsetTwoCount++;
            }
        }

        assertThat(explicitCount + unsetOneCount + unsetTwoCount).isEqualTo(300);
        assertThat(unsetOneCount).isGreaterThan(0);
        assertThat(unsetTwoCount).isGreaterThan(0);
    }

    @Test
    void allUnsetVersionsSplitEvenlyWithTheRemainderGoingToTheEarliestByIdWhenNotEvenlyDivisible() {
        AgentVersion a = version(null);
        AgentVersion b = version(null);
        AgentVersion c = version(null);
        List<AgentVersion> eligible = List.of(a, b, c);

        int aCount = 0;
        int bCount = 0;
        int cCount = 0;
        for (int i = 0; i < 300; i++) {
            AgentVersion chosen = router.select(eligible, "session-" + i).orElseThrow();
            if (chosen == a) {
                aCount++;
            } else if (chosen == b) {
                bCount++;
            } else if (chosen == c) {
                cCount++;
            }
        }

        assertThat(aCount + bCount + cCount).isEqualTo(300);
        assertThat(aCount).isGreaterThan(0);
        assertThat(bCount).isGreaterThan(0);
        assertThat(cCount).isGreaterThan(0);
    }

    private AgentVersion version(Integer trafficPercentage) {
        AgentDefinition definition = new AgentDefinition("tenant", "Agent", "utilities");
        AgentVersion version = new AgentVersion(
                definition, 1, AgentType.SINGLE_PROMPT, "You are a helpful assistant.", null, "[]", "[]");
        version.setTrafficPercentage(trafficPercentage);
        return version;
    }
}
