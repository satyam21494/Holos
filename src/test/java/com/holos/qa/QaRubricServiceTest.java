package com.holos.qa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class QaRubricServiceTest {

    private static final String TENANT_A = "acme-bank";
    private static final String TENANT_B = "other-bank";

    @Autowired
    private QaRubricService service;

    @Test
    void registersAndFindsAnEnabledRubricAndRoundTripsItsCriteria() {
        List<RubricCriterion> criteria = List.of(
                new RubricCriterion("identity_verified", "Verified identity?", 2.0, 5),
                new RubricCriterion("resolved_issue", "Resolved the issue?", 3.0, 5)
        );

        service.register(TENANT_A, "standard-qa", "Standard QA rubric", criteria);

        Optional<QaRubric> found = service.findEnabled(TENANT_A, "standard-qa");
        assertThat(found).isPresent();
        assertThat(found.get().getRubricId()).startsWith("qar_");
        assertThat(service.readCriteria(found.get())).isEqualTo(criteria);
    }

    @Test
    void aMalformedRubricIsRejectedBeforeAnyRowIsWritten() {
        List<RubricCriterion> duplicateKeys = List.of(
                new RubricCriterion("tone", "Tone", 1.0, 5),
                new RubricCriterion("tone", "Tone again", 1.0, 5)
        );

        assertThatThrownBy(() -> service.register(TENANT_A, "broken", null, duplicateKeys))
                .isInstanceOf(RubricValidationException.class)
                .hasMessageContaining("Duplicate criterion key");
        assertThat(service.findEnabled(TENANT_A, "broken")).isEmpty();
    }

    @Test
    void anEmptyCriteriaListIsRejected() {
        assertThatThrownBy(() -> service.register(TENANT_A, "empty", null, List.of()))
                .isInstanceOf(RubricValidationException.class)
                .hasMessageContaining("at least one criterion");
    }

    @Test
    void aTenantCannotDeclareTheSameRubricNameTwice() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));

        assertThatThrownBy(() -> service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("other", "Other", 1.0, 5))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already declared");
    }

    @Test
    void twoDifferentTenantsMayDeclareTheSameRubricName() {
        List<RubricCriterion> criteria = List.of(new RubricCriterion("tone", "Tone", 1.0, 5));

        service.register(TENANT_A, "standard-qa", null, criteria);
        service.register(TENANT_B, "standard-qa", null, criteria);

        assertThat(service.findEnabled(TENANT_A, "standard-qa")).isPresent();
        assertThat(service.findEnabled(TENANT_B, "standard-qa")).isPresent();
    }

    @Test
    void disablingARubricMakesItNoLongerFindableAsEnabledButStillListed() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));

        service.disable(TENANT_A, "standard-qa");

        assertThat(service.findEnabled(TENANT_A, "standard-qa")).isEmpty();
        List<QaRubric> listed = service.listForTenant(TENANT_A);
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).isEnabled()).isFalse();
    }

    @Test
    void disablingAnotherTenantsRubricIsRejected() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));

        assertThatThrownBy(() -> service.disable(TENANT_B, "standard-qa"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown rubric");
    }

    @Test
    void requiringAnUnknownRubricThrowsEntityNotFound() {
        assertThatThrownBy(() -> service.require(TENANT_A, "no-such-rubric"))
                .isInstanceOf(jakarta.persistence.EntityNotFoundException.class)
                .hasMessageContaining("Unknown rubric");
    }

    @Test
    void configuringSamplingAttachesItToTheRubric() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));
        Instant from = Instant.now();
        Instant until = from.plusSeconds(86_400);

        service.configureSampling(TENANT_A, "standard-qa", 25, 30, from, until);

        QaRubric rubric = service.require(TENANT_A, "standard-qa");
        assertThat(rubric.getSampleRatePercent()).isEqualTo(25);
        assertThat(rubric.getMinDurationSeconds()).isEqualTo(30);
        assertThat(rubric.getSamplingEffectiveFrom()).isEqualTo(from);
        assertThat(rubric.getSamplingEffectiveUntil()).isEqualTo(until);
    }

    @Test
    void clearingSamplingSetsEveryFieldBackToNull() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));
        service.configureSampling(TENANT_A, "standard-qa", 25, 30, Instant.now(), null);

        service.configureSampling(TENANT_A, "standard-qa", null, null, null, null);

        QaRubric rubric = service.require(TENANT_A, "standard-qa");
        assertThat(rubric.getSampleRatePercent()).isNull();
        assertThat(rubric.getMinDurationSeconds()).isNull();
        assertThat(rubric.getSamplingEffectiveFrom()).isNull();
        assertThat(rubric.getSamplingEffectiveUntil()).isNull();
    }

    @Test
    void aSampleRatePercentOutsideOneToOneHundredIsRejected() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));

        assertThatThrownBy(() -> service.configureSampling(TENANT_A, "standard-qa", 0, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sampleRatePercent");
        assertThatThrownBy(() -> service.configureSampling(TENANT_A, "standard-qa", 101, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sampleRatePercent");
    }

    @Test
    void aNegativeMinDurationIsRejected() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));

        assertThatThrownBy(() -> service.configureSampling(TENANT_A, "standard-qa", null, -1, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minDurationSeconds");
    }

    @Test
    void anEffectiveFromAtOrAfterEffectiveUntilIsRejected() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new RubricCriterion("tone", "Tone", 1.0, 5)));
        Instant now = Instant.now();

        assertThatThrownBy(() -> service.configureSampling(TENANT_A, "standard-qa", null, null, now, now))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("effectiveFrom must be before effectiveUntil");
    }

    @Test
    void configuringSamplingForAnUnknownRubricIsRejected() {
        assertThatThrownBy(() -> service.configureSampling(TENANT_A, "no-such-rubric", 50, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown rubric");
    }
}
