package com.holos.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.holos.events.OutboxEvent;
import com.holos.events.OutboxEventRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TenantPlatformApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void exposesAllIndustryModules() throws Exception {
        mockMvc.perform(get("/api/v1/platform/industry-modules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(9)))
                .andExpect(jsonPath("$[0].slug", is("consumer-services")))
                .andExpect(jsonPath("$[0].workflowKeys", hasItems(
                        "faq",
                        "appointment_book",
                        "emergency_service_request",
                        "human_handoff"
                )));
    }

    @Test
    void onboardsManyConsumerServicesTenantsAndScopesRequestsByTenant() throws Exception {
        onboard("acme-home-services");
        onboard("northstar-repairs");

        mockMvc.perform(post("/api/v1/tenants/acme-home-services/consumer-services/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerReference": "customer-opaque-1001",
                                  "type": "APPOINTMENT_BOOK",
                                  "summary": "Book an appliance repair visit",
                                  "externalReference": "crm-1001"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId", is("acme-home-services")))
                .andExpect(jsonPath("$.status", is("OPEN")));

        mockMvc.perform(get("/api/v1/tenants/northstar-repairs/consumer-services/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    /** {@code TenantOnboardingService} used {@code DomainEvent.now()} (ambient
     * {@code TenantContextHolder}) rather than {@code DomainEvent.forTenant()} — since onboarding
     * is a platform-admin operation with no ambient tenant context to read (there is no "current
     * tenant" before the tenant exists), the event carried a null {@code tenantId} even though the
     * tenant it's about is completely unambiguous. Found live while verifying the Stage 8 webhook
     * relay, whose fan-out has nothing to match a null-tenant event against. */
    @Test
    void tenantOnboardedEventCarriesTheRealTenantIdNotNull() throws Exception {
        onboard("webhook-tenant-id-regression");

        List<OutboxEvent> events = outboxEventRepository.findAll().stream()
                .filter(event -> "TenantOnboarded".equals(event.getType())
                        && "webhook-tenant-id-regression".equals(event.getAggregateId()))
                .toList();

        assertThat(events).hasSize(1);
        assertThat(events.get(0).getTenantId()).isEqualTo("webhook-tenant-id-regression");
    }

    private void onboard(String tenantId) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "tenantId": "%s",
                                  "displayName": "%s",
                                  "industry": "CONSUMER_SERVICES",
                                  "timezone": "Asia/Kolkata",
                                  "defaultLanguage": "en-IN"
                                }
                                """.formatted(tenantId, tenantId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenantId", is(tenantId)))
                .andExpect(jsonPath("$.industry", is("CONSUMER_SERVICES")));
    }
}
