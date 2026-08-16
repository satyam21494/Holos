package com.holos.postcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PostCallAnalysisSchemaServiceTest {

    private static final String TENANT_A = "acme-bank";
    private static final String TENANT_B = "other-bank";

    @Autowired
    private PostCallAnalysisSchemaService service;

    @Test
    void registersAndFindsAnEnabledSchemaAndRoundTripsItsFields() {
        List<AnalysisField> fields = List.of(
                new AnalysisField("offered_refund", "Offered a refund?", AnalysisFieldType.BOOLEAN, List.of()),
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.SELECTOR,
                        List.of("resolved", "escalated"))
        );

        service.register(TENANT_A, "standard-qa", "Standard post-call QA schema", fields);

        Optional<PostCallAnalysisSchema> found = service.findEnabled(TENANT_A, "standard-qa");
        assertThat(found).isPresent();
        assertThat(found.get().getSchemaId()).startsWith("pcas_");
        assertThat(service.readFields(found.get())).isEqualTo(fields);
    }

    @Test
    void aMalformedSchemaIsRejectedBeforeAnyRowIsWritten() {
        List<AnalysisField> duplicateKeys = List.of(
                new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of()),
                new AnalysisField("outcome", "Outcome again", AnalysisFieldType.BOOLEAN, List.of())
        );

        assertThatThrownBy(() -> service.register(TENANT_A, "broken", null, duplicateKeys))
                .isInstanceOf(ExtractionSchemaValidationException.class)
                .hasMessageContaining("Duplicate field key");
        assertThat(service.findEnabled(TENANT_A, "broken")).isEmpty();
    }

    @Test
    void anEmptyFieldListIsRejected() {
        assertThatThrownBy(() -> service.register(TENANT_A, "empty", null, List.of()))
                .isInstanceOf(ExtractionSchemaValidationException.class)
                .hasMessageContaining("at least one field");
    }

    @Test
    void aTenantCannotDeclareTheSameSchemaNameTwice() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())));

        assertThatThrownBy(() -> service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("other", "Other", AnalysisFieldType.TEXT, List.of()))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already declared");
    }

    @Test
    void twoDifferentTenantsMayDeclareTheSameSchemaName() {
        List<AnalysisField> fields =
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of()));

        service.register(TENANT_A, "standard-qa", null, fields);
        service.register(TENANT_B, "standard-qa", null, fields);

        assertThat(service.findEnabled(TENANT_A, "standard-qa")).isPresent();
        assertThat(service.findEnabled(TENANT_B, "standard-qa")).isPresent();
    }

    @Test
    void disablingASchemaMakesItNoLongerFindableAsEnabledButStillListed() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())));

        service.disable(TENANT_A, "standard-qa");

        assertThat(service.findEnabled(TENANT_A, "standard-qa")).isEmpty();
        List<PostCallAnalysisSchema> listed = service.listForTenant(TENANT_A);
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).isEnabled()).isFalse();
    }

    @Test
    void disablingAnotherTenantsSchemaIsRejected() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())));

        assertThatThrownBy(() -> service.disable(TENANT_B, "standard-qa"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown schema");
    }

    @Test
    void configuringAWebhookAttachesItToTheSchema() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())));

        service.configureWebhookDelivery(TENANT_A, "standard-qa", "https://api.example.com/hook");

        assertThat(service.findEnabled(TENANT_A, "standard-qa").get().getWebhookUrl())
                .isEqualTo("https://api.example.com/hook");
    }

    @Test
    void clearingAWebhookSetsItBackToNull() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())));
        service.configureWebhookDelivery(TENANT_A, "standard-qa", "https://api.example.com/hook");

        service.configureWebhookDelivery(TENANT_A, "standard-qa", null);

        assertThat(service.findEnabled(TENANT_A, "standard-qa").get().getWebhookUrl()).isNull();
    }

    @Test
    void aWebhookPointedAtALoopbackAddressIsRejected() {
        service.register(TENANT_A, "standard-qa", null,
                List.of(new AnalysisField("outcome", "Outcome", AnalysisFieldType.TEXT, List.of())));

        assertThatThrownBy(() -> service.configureWebhookDelivery(TENANT_A, "standard-qa", "http://127.0.0.1:8080/hook"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Refusing to configure");
        assertThat(service.findEnabled(TENANT_A, "standard-qa").get().getWebhookUrl()).isNull();
    }

    @Test
    void configuringAWebhookForAnUnknownSchemaIsRejected() {
        assertThatThrownBy(() -> service.configureWebhookDelivery(TENANT_A, "no-such-schema", "https://example.com/hook"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown schema");
    }
}
