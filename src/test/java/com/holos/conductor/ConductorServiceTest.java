package com.holos.conductor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.holos.agent.AgentDefinitionRepository;
import com.holos.agent.AgentType;
import com.holos.agent.AgentVersionRepository;
import com.holos.agent.AgentVersionService;
import com.holos.knowledgebase.SafeUrlFetcher;
import com.holos.tenant.ExpectedCallVolume;
import com.holos.tenant.TenantOnboardingRequest;
import com.holos.tenant.TenantOnboardingService;
import com.holos.tenant.TenantPersona;
import com.holos.tenant.TenantRepository;
import com.holos.industry.IndustryType;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** {@link SafeUrlFetcher} is mocked here rather than pointed at a real local server: its own SSRF
 * guard refuses loopback addresses by design (see {@code SafeUrlFetcherTest}), so a genuine local
 * stub server is exactly what it is built to reject. Real persistence ({@link TenantRepository},
 * {@link AgentVersionService}) is exercised for real via {@code @SpringBootTest}. */
@SpringBootTest
@Transactional
class ConductorServiceTest {

    private static final String TENANT = "conductor-test-tenant";

    @Autowired
    private TenantOnboardingService tenantOnboardingService;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private AgentVersionService agentVersionService;

    @Autowired
    private AgentDefinitionRepository agentDefinitionRepository;

    @Autowired
    private AgentVersionRepository agentVersionRepository;

    @Test
    void draftingCreatesARealSinglePromptAgentAndVersion() {
        tenantOnboardingService.onboard(new TenantOnboardingRequest(
                TENANT, "Conductor Test Co", IndustryType.UTILITIES, null, null, "owner@conductor.example",
                TenantPersona.BUSINESS, ExpectedCallVolume.UNDER_1000));

        SafeUrlFetcher fetcher = mock(SafeUrlFetcher.class);
        when(fetcher.fetch("https://acme.example")).thenReturn("<html><body>Acme sells widgets.</body></html>");
        ConductorProperties properties = new ConductorProperties();
        AgentDraftPort fakePort = new AgentDraftPort() {
            @Override
            public Optional<AgentDraft> draft(AgentDraftRequest request) {
                assertThat(request.websiteText()).contains("Acme sells widgets.");
                return Optional.of(new AgentDraft("Acme Support Agent", "You are Acme's phone agent."));
            }

            @Override
            public String providerName() {
                return "fake";
            }
        };
        ConductorService service = new ConductorService(
                fetcher, fakePort, properties, tenantRepository, agentVersionService);

        DraftAgentResponse response = service.draftAgent(TENANT, new DraftAgentRequest("https://acme.example", null));

        assertThat(response.name()).isEqualTo("Acme Support Agent");
        assertThat(response.promptText()).isEqualTo("You are Acme's phone agent.");
        assertThat(response.agentId()).startsWith("agt_");
        assertThat(response.versionId()).startsWith("ver_");

        var agents = agentDefinitionRepository.findByTenantId(TENANT);
        assertThat(agents).hasSize(1);
        assertThat(agents.get(0).getIndustry()).isEqualTo(IndustryType.UTILITIES.slug());

        var version = agentVersionRepository.findByVersionId(response.versionId()).orElseThrow();
        assertThat(version.getAgentType()).isEqualTo(AgentType.SINGLE_PROMPT);
        assertThat(version.getPromptText()).isEqualTo("You are Acme's phone agent.");
    }

    @Test
    void aPortThatDeclinesToDraftRaisesAClearUnavailableError() {
        tenantOnboardingService.onboard(new TenantOnboardingRequest(
                "conductor-test-unavailable", "Co", IndustryType.UTILITIES, null, null, "owner@conductor.example",
                null, null));

        SafeUrlFetcher fetcher = mock(SafeUrlFetcher.class);
        when(fetcher.fetch("https://acme.example")).thenReturn("<html></html>");
        AgentDraftPort decliningPort = new AgentDraftPort() {
            @Override
            public Optional<AgentDraft> draft(AgentDraftRequest request) {
                return Optional.empty();
            }

            @Override
            public String providerName() {
                return "fake";
            }
        };
        ConductorService service = new ConductorService(
                fetcher, decliningPort, new ConductorProperties(), tenantRepository, agentVersionService);

        assertThatThrownBy(() -> service.draftAgent(
                "conductor-test-unavailable", new DraftAgentRequest("https://acme.example", null)))
                .isInstanceOf(AgentDraftUnavailableException.class);

        assertThat(agentDefinitionRepository.findByTenantId("conductor-test-unavailable")).isEmpty();
    }

    @Test
    void websiteTextLongerThanTheConfiguredLimitIsTruncatedBeforeReachingThePort() {
        tenantOnboardingService.onboard(new TenantOnboardingRequest(
                "conductor-test-truncate", "Co", IndustryType.UTILITIES, null, null, "owner@conductor.example",
                null, null));

        SafeUrlFetcher fetcher = mock(SafeUrlFetcher.class);
        when(fetcher.fetch("https://acme.example")).thenReturn("<html><body>" + "x".repeat(500) + "</body></html>");
        ConductorProperties properties = new ConductorProperties();
        properties.setMaxWebsiteCharacters(50);
        AgentDraftPort capturingPort = new AgentDraftPort() {
            @Override
            public Optional<AgentDraft> draft(AgentDraftRequest request) {
                assertThat(request.websiteText()).hasSize(50);
                return Optional.of(new AgentDraft("Agent", "Prompt"));
            }

            @Override
            public String providerName() {
                return "fake";
            }
        };
        ConductorService service = new ConductorService(
                fetcher, capturingPort, properties, tenantRepository, agentVersionService);

        service.draftAgent("conductor-test-truncate", new DraftAgentRequest("https://acme.example", null));
    }
}
