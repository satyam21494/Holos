package com.holos.tools.custom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.industry.IndustryType;
import com.holos.tools.ToolAuthLevel;
import com.holos.tools.ToolIdempotency;
import com.holos.tools.ToolPiiClass;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class CustomToolDefinitionServiceTest {

    private static final String TENANT_A = "acme-bank";
    private static final String TENANT_B = "other-bank";

    @Autowired
    private CustomToolDefinitionService service;

    @Test
    void registersAndFindsAnEnabledCustomTool() {
        service.register(
                TENANT_A, "check_loyalty_points", "Look up loyalty points.",
                Set.of(IndustryType.FINANCIAL_SERVICES), "https://api.acme-bank.example/loyalty",
                "{\"type\":\"object\"}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );

        Optional<CustomToolDefinition> found = service.findEnabled(TENANT_A, "check_loyalty_points");

        assertThat(found).isPresent();
        assertThat(found.get().getCustomToolId()).startsWith("ctool_");
        assertThat(found.get().industrySet()).containsExactly(IndustryType.FINANCIAL_SERVICES);
    }

    @Test
    void aToolNameCollidingWithABuiltInToolIsRejected() {
        assertThatThrownBy(() -> service.register(
                TENANT_A, "balance_inquiry", "Shadowing the platform tool.",
                Set.of(), "https://api.acme-bank.example/balance",
                "{}", ToolAuthLevel.NONE, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already a built-in tool");
    }

    @Test
    void aTenantCannotDeclareTheSameToolNameTwice() {
        service.register(
                TENANT_A, "check_loyalty_points", "First declaration.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );

        assertThatThrownBy(() -> service.register(
                TENANT_A, "check_loyalty_points", "Second declaration.",
                Set.of(), "https://api.acme-bank.example/loyalty-v2",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already declared");
    }

    @Test
    void twoDifferentTenantsMayDeclareTheSameToolName() {
        service.register(
                TENANT_A, "check_loyalty_points", "Tenant A's tool.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );
        service.register(
                TENANT_B, "check_loyalty_points", "Tenant B's tool.",
                Set.of(), "https://api.other-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );

        assertThat(service.findEnabled(TENANT_A, "check_loyalty_points").get().getEndpointUrl())
                .contains("acme-bank");
        assertThat(service.findEnabled(TENANT_B, "check_loyalty_points").get().getEndpointUrl())
                .contains("other-bank");
    }

    @Test
    void anEndpointPointedAtALoopbackAddressIsRejectedAtRegistration() {
        assertThatThrownBy(() -> service.register(
                TENANT_A, "check_loyalty_points", "Points at localhost.",
                Set.of(), "http://127.0.0.1:8080/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Refusing to register");
    }

    @Test
    void malformedRequestSchemaJsonIsRejectedAtRegistration() {
        assertThatThrownBy(() -> service.register(
                TENANT_A, "check_loyalty_points", "Bad schema.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{not json", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid JSON document");
    }

    @Test
    void aStateChangingCustomToolMayNotSkipAuthenticationAnyMoreThanABuiltInToolCan() {
        assertThatThrownBy(() -> service.register(
                TENANT_A, "silent_refund", "State-changing but no auth required.",
                Set.of(), "https://api.acme-bank.example/refund",
                "{}", ToolAuthLevel.NONE, ToolPiiClass.FINANCIAL,
                ToolIdempotency.NON_IDEMPOTENT, true, 5000, 1
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must require customer authentication");
    }

    @Test
    void disablingAToolMakesItNoLongerFindableAsEnabledButStillListed() {
        service.register(
                TENANT_A, "check_loyalty_points", "Look up loyalty points.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );

        service.disable(TENANT_A, "check_loyalty_points");

        assertThat(service.findEnabled(TENANT_A, "check_loyalty_points")).isEmpty();
        List<CustomToolDefinition> listed = service.listForTenant(TENANT_A);
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).isEnabled()).isFalse();
    }

    @Test
    void disablingAnotherTenantsToolIsRejected() {
        service.register(
                TENANT_A, "check_loyalty_points", "Tenant A's tool.",
                Set.of(), "https://api.acme-bank.example/loyalty",
                "{}", ToolAuthLevel.IDENTIFIED, ToolPiiClass.NONE,
                ToolIdempotency.READ_ONLY, false, 5000, 3
        );

        assertThatThrownBy(() -> service.disable(TENANT_B, "check_loyalty_points"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Unknown custom tool");
    }
}
