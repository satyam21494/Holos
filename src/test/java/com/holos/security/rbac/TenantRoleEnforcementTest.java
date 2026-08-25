package com.holos.security.rbac;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentDefinitionCreateRequest;
import com.holos.agent.AgentType;
import com.holos.agent.AgentVersionCreateRequest;
import com.holos.agent.AgentVersionPromoteRequest;
import com.holos.agent.AgentVersionStatus;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Proves the actual authorization outcome the whole RBAC slice exists for: an
 * {@code AGENT_DESIGNER}-authenticated request is refused ({@code 403}) on every
 * tenant-administration controller, while the identical request from a {@code TENANT_ADMIN}
 * succeeds. Uses directly-constructed {@link OAuth2AuthenticationToken}s rather than a full OIDC
 * round trip -- {@code SsoLoginFlowTest} already proves the redirect/registration-resolution layer
 * end to end; this test isolates the authorization decision itself.
 */
@SpringBootTest(properties = {
        "agent.security.enabled=true",
        "agent.security.users.admin.username=admin",
        "agent.security.users.admin.password={noop}admin-pass",
        "agent.security.users.support.username=support",
        "agent.security.users.support.password={noop}support-pass",
        "agent.security.users.operator.username=operator",
        "agent.security.users.operator.password={noop}operator-pass",
        "agent.security.users.auditor.username=auditor",
        "agent.security.users.auditor.password={noop}auditor-pass"
})
@AutoConfigureMockMvc
class TenantRoleEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private com.holos.service.BankingVoiceAgentService bankingVoiceAgentService;

    private OAuth2AuthenticationToken principal(String tenantId, String role) {
        DefaultOAuth2User user = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_" + role)), Map.of("sub", "user@example.com"), "sub");
        return new OAuth2AuthenticationToken(user, user.getAuthorities(), tenantId);
    }

    private void onboard(String tenant) throws Exception {
        mockMvc.perform(post("/api/v1/platform/tenants")
                        .with(httpBasic("admin", "admin-pass"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                tenant, "RBAC Enforcement Co", IndustryType.RETAIL, null, null, "owner@rbac.example", null, null))))
                .andExpect(status().isCreated());
    }

    @Test
    void agentDesignerIsRefusedOnEverySingleTenantAdministrationController() throws Exception {
        String tenant = "rbac-enforce-designer-denied";
        onboard(tenant);
        var designer = authentication(principal(tenant, "AGENT_DESIGNER"));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/sso/connection").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/account").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/crm/connection").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/webhooks").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/roles").with(designer))
                .andExpect(status().isForbidden());
    }

    @Test
    void tenantAdminSucceedsOnEverySingleTenantAdministrationController() throws Exception {
        String tenant = "rbac-enforce-admin-allowed";
        onboard(tenant);
        var admin = authentication(principal(tenant, "TENANT_ADMIN"));

        // 404 (no connection/account configured yet) still proves the request reached the
        // controller -- a role rejection would be 403 before the handler ever runs.
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/sso/connection").with(admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys").with(admin))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/billing/account").with(admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/webhooks").with(admin))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/roles").with(admin))
                .andExpect(status().isOk());
    }

    @Test
    void agentDesignerCanCreateAgentsAndVersionsAndPromoteToStagingButNotProduction() throws Exception {
        String tenant = "rbac-enforce-agent-lifecycle";
        onboard(tenant);
        var designer = authentication(principal(tenant, "AGENT_DESIGNER"));

        String agentBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .with(designer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgentDefinitionCreateRequest("Support Agent", "retail"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(agentBody).path("agentId").asText();

        String versionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .with(designer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AgentVersionCreateRequest(
                                        AgentType.SINGLE_PROMPT, "You are a helpful agent.", null, null, null, null,
                                        null, null, null, null, null, null, null, null, null, null, null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(versionBody).path("versionId").asText();

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .with(designer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgentVersionPromoteRequest(AgentVersionStatus.STAGING, "designer@example.com"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .with(designer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgentVersionPromoteRequest(AgentVersionStatus.PRODUCTION, "designer@example.com"))))
                .andExpect(status().isForbidden());

        var admin = authentication(principal(tenant, "TENANT_ADMIN"));
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgentVersionPromoteRequest(AgentVersionStatus.PRODUCTION, "admin@example.com"))))
                .andExpect(status().isOk());
    }

    /**
     * Registering (or disabling) a custom tool through {@code ToolCatalogController} points the
     * platform at an arbitrary tenant-supplied URL it will later call during real conversations —
     * the exact risk {@code CustomToolController}'s own {@code /custom-tools} sibling already gates
     * at {@code TENANT_ADMIN}. This proves the newer {@code /tools} door now applies the same bar,
     * closing the privilege-escalation gap this test would otherwise have missed.
     */
    @Test
    void agentDesignerIsRefusedOnCustomToolRegistrationAndDisableButTenantAdminSucceeds() throws Exception {
        String tenant = "rbac-enforce-tool-catalog";
        onboard(tenant);
        var designer = authentication(principal(tenant, "AGENT_DESIGNER"));
        var admin = authentication(principal(tenant, "TENANT_ADMIN"));

        String toolBody = """
                {
                  "toolName": "policy_lookup",
                  "description": "Look up a policy in our own system",
                  "industries": ["UTILITIES"],
                  "endpointUrl": "https://api.example.com/policy",
                  "requestSchemaJson": "{\\"type\\":\\"object\\"}",
                  "authLevel": "NONE",
                  "piiClass": "NONE",
                  "idempotency": "READ_ONLY",
                  "confirmationRequired": false,
                  "timeoutMs": 2000,
                  "maxAttempts": 2
                }
                """;

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/tools/custom")
                        .with(designer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toolBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/tenants/" + tenant + "/tools/custom/policy_lookup")
                        .with(designer))
                .andExpect(status().isForbidden());

        // Reading the catalogue (the graph builder's Tools panel) stays open to a designer.
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/tools").with(designer))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/tools/custom")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toolBody))
                .andExpect(status().isCreated());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/tenants/" + tenant + "/tools/custom/policy_lookup")
                        .with(admin))
                .andExpect(status().isNoContent());
    }

    /**
     * Live-call takeover/transfer/accept/resume mutate a real call's state — the same bar as any
     * other privileged tenant action, closed here after {@code LiveCallController} was found to
     * carry no authorization check at all beyond tenant membership.
     */
    @Test
    void agentDesignerIsRefusedOnLiveCallSupervisionButTenantAdminReachesTheHandler() throws Exception {
        String tenant = "rbac-enforce-live-call";
        onboard(tenant);
        var designer = authentication(principal(tenant, "AGENT_DESIGNER"));
        var admin = authentication(principal(tenant, "TENANT_ADMIN"));

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/calls/no-such-session/takeover").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/calls/no-such-session/transfer").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/calls/no-such-session/accept").with(designer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/calls/no-such-session/resume").with(designer))
                .andExpect(status().isForbidden());

        // 404 (no such live call) still proves the request reached the handler — a role rejection
        // would be 403 before the handler ever runs, the same convention used elsewhere in this test.
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/calls/no-such-session/takeover").with(admin))
                .andExpect(status().isNotFound());
    }

    /**
     * The H6 fix: {@code promotedBy} is now resolved from the authenticated principal, not trusted
     * as a plain request field. {@code principal(...)} always authenticates as subject
     * {@code user@example.com} regardless of the {@code promotedBy} the request body claims — this
     * proves the forged value never reaches the persisted audit trail.
     */
    @Test
    void promotedByIsTheAuthenticatedPrincipalNotWhateverTheRequestBodyClaims() throws Exception {
        String tenant = "rbac-enforce-promoted-by-actor";
        onboard(tenant);
        var admin = authentication(principal(tenant, "TENANT_ADMIN"));

        String agentBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgentDefinitionCreateRequest("Actor Agent", "retail"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(agentBody).path("agentId").asText();

        String versionBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new com.holos.agent.AgentVersionCreateRequest(
                                        AgentType.SINGLE_PROMPT, "You are a helpful agent.", null, null, null, null,
                                        null, null, null, null, null, null, null, null, null, null, null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String versionId = objectMapper.readTree(versionBody).path("versionId").asText();

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents/" + agentId + "/versions/" + versionId + "/promote")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AgentVersionPromoteRequest(AgentVersionStatus.STAGING, "attacker@forged.example"))))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                        "$.promotedBy", org.hamcrest.Matchers.is("user@example.com")));
    }

    /** The H5 fix, live-call side — see {@link #promotedByIsTheAuthenticatedPrincipalNotWhateverTheRequestBodyClaims}
     * for the same fix on the agent-promotion path. */
    @Test
    void takeoverOperatorIsTheAuthenticatedPrincipalNotTheQueryParameter() throws Exception {
        String tenant = "rbac-enforce-operator-actor";
        onboard(tenant);
        var admin = authentication(principal(tenant, "TENANT_ADMIN"));
        bankingVoiceAgentService.startSession("rbac-operator-call", "+15551234567", "", "VOICE", tenant);

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/calls/rbac-operator-call/takeover")
                        .with(admin)
                        .param("operator", "attacker@forged.example"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                        "$.operatorUser", org.hamcrest.Matchers.is("user@example.com")));
    }

    /** The H6 fix, Vibe Agent Studio side — {@code requestedBy}/{@code appliedBy} are resolved from
     * the authenticated principal exactly like {@code promotedBy}. */
    @Test
    void vibeStudioRequestedByAndAppliedByAreTheAuthenticatedPrincipalNotWhateverTheRequestBodyClaims() throws Exception {
        String tenant = "rbac-enforce-vibe-actor";
        onboard(tenant);
        var admin = authentication(principal(tenant, "TENANT_ADMIN"));

        String agentBody = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/agents")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AgentDefinitionCreateRequest("Vibe Actor Agent", "utilities"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String agentId = objectMapper.readTree(agentBody).path("agentId").asText();

        String generationPath = "/api/v1/tenants/" + tenant + "/agents/" + agentId + "/vibe/generations";
        String generatedBody = mockMvc.perform(post(generationPath)
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "objective": "Report a power outage and route unresolved cases to support.",
                                  "context": "Residential electricity support in India",
                                  "requestedBy": "attacker@forged.example"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                        "$.createdBy", org.hamcrest.Matchers.is("user@example.com")))
                .andReturn().getResponse().getContentAsString();
        String generationId = objectMapper.readTree(generatedBody).path("generationId").asText();

        mockMvc.perform(post(generationPath + "/" + generationId + "/apply")
                        .with(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"appliedBy\":\"attacker@forged.example\"}"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                        "$.generation.appliedBy", org.hamcrest.Matchers.is("user@example.com")));
    }
}
