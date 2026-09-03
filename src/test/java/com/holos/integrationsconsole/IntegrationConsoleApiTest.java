package com.holos.integrationsconsole;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.provider.crm.CrmInteraction;
import com.holos.provider.crm.TenantRoutedCrmSyncPort;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "agent.provider.crm=tenant-routed", "agent.provider.calendar=tenant-routed", "agent.provider.datasource=tenant-routed",
        "agent.integrations.oauth.google.client-id=test-google-id", "agent.integrations.oauth.google.client-secret=test-google-secret",
        "agent.integrations.oauth.salesforce.client-id=test-sf-id", "agent.integrations.oauth.salesforce.client-secret=test-sf-secret",
        "agent.integrations.oauth.redirect-uris=https://console.example/integrations"
})
@AutoConfigureMockMvc
class IntegrationConsoleApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean IntegrationHttpClient http;
    @MockitoBean TenantRoutedCrmSyncPort port;
    @MockitoSpyBean IntegrationUrlPolicy urls;

    @BeforeEach void avoidExternalNetwork() { doNothing().when(urls).validatePublic(anyString()); }
    private String base(String tenant) { return "/api/v1/tenants/" + tenant; }
    private void connect(String tenant) throws Exception {
        mvc.perform(put(base(tenant) + "/crm/connection").with(user("operator"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"provider\":\"HUBSPOT\",\"accessToken\":\"sensitive-test-token\"}"))
                .andExpect(status().isOk());
    }
    private void mapping(String tenant, boolean enabled) throws Exception {
        mvc.perform(put(base(tenant) + "/integrations/connections/crm/mapping")
                .contentType(MediaType.APPLICATION_JSON).content("{\"direction\":\"OUTBOUND\",\"enabled\":" + enabled
                        + ",\"fields\":{\"customerPhoneNumber\":\"phone\",\"customerName\":\"name\",\"summary\":\"result\"}}"))
                .andExpect(status().isOk());
    }
    private String payload(String key) { return "{\"confirmed\":true,\"idempotencyKey\":\"" + key + "\",\"payload\":{\"phone\":\"+15550001111\",\"name\":\"A customer\",\"result\":\"Private result\"}}"; }

    @Test void catalogIsSearchableAndManualCallsAreAudited() throws Exception {
        connect("console-catalog");
        mvc.perform(get(base("console-catalog") + "/integrations/catalog").param("q", "salesforce"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].directions[0]").value("OUTBOUND"))
                .andExpect(jsonPath("$[0].oauthConfigured").value(true)).andExpect(jsonPath("$[0].oauthScopes[0]").value("api"));
        String response = mvc.perform(get(base("console-catalog") + "/integrations/connections"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].credentialStatus").value("EXPIRY_UNKNOWN"))
                .andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("sensitive-test-token");
        mvc.perform(get(base("console-catalog") + "/integrations/activity").param("limit", "200"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].action").value("CONNECTED"))
                .andExpect(jsonPath("$[0].actor").value("operator"));
        mvc.perform(get(base("other-tenant") + "/integrations/activity")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test void unsupportedMappingsAndUnconfirmedWritesAreRejected() throws Exception {
        connect("console-unsupported");
        mvc.perform(put(base("console-unsupported") + "/integrations/connections/crm/mapping")
                .contentType(MediaType.APPLICATION_JSON).content("{\"direction\":\"BIDIRECTIONAL\",\"enabled\":true,\"fields\":{}}"))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(post(base("console-unsupported") + "/integrations/connections/crm/sync-jobs")
                .contentType(MediaType.APPLICATION_JSON).content(payload("bad").replace("true", "false"))).andExpect(status().isBadRequest());
        verifyNoInteractions(port);
    }

    @Test void mappingTransformsActualOutboundJobAndDeduplicates() throws Exception {
        String tenant = "console-job";
        connect(tenant); mapping(tenant, true);
        String path = base(tenant) + "/integrations/connections/crm/sync-jobs";
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(payload("request-1")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.attempts").value(1)).andReturn().getResponse().getContentAsString();
        String id = mapper.readTree(response).path("id").asText();
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(payload("request-1")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        var interaction = ArgumentCaptor.forClass(CrmInteraction.class);
        verify(port, times(1)).syncInteraction(interaction.capture());
        assertThat(interaction.getValue().customerPhoneNumber()).isEqualTo("+15550001111");
        assertThat(interaction.getValue().summary()).isEqualTo("Private result");
        String encrypted = jdbc.queryForObject("SELECT interaction_json FROM integration_console_sync_job WHERE id=?", String.class, id);
        assertThat(encrypted).startsWith("enc:v1:").doesNotContain("Private result");
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(payload("request-1").replace("Private result", "Different")))
                .andExpect(status().isConflict());
        mvc.perform(get(base("other-tenant") + "/integrations/connections/crm/sync-jobs")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test void replacementAndDisconnectBlockEnabledMappingInLegacyApisToo() throws Exception {
        String tenant = "console-dependencies";
        connect(tenant); mapping(tenant, true);
        mvc.perform(get(base(tenant) + "/integrations/connections/crm/dependencies"))
                .andExpect(jsonPath("$.canDisconnect").value(false));
        mvc.perform(delete(base(tenant) + "/crm/connection")).andExpect(status().isConflict());
        mvc.perform(put(base(tenant) + "/crm/connection").contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"HUBSPOT\",\"accessToken\":\"replacement\"}")).andExpect(status().isConflict());
        mapping(tenant, false);
        mvc.perform(post(base(tenant) + "/integrations/connections/crm/disconnect").contentType(MediaType.APPLICATION_JSON)
                .content("{\"confirmed\":true}")).andExpect(status().isNoContent());
        mvc.perform(get(base(tenant) + "/integrations/activity")).andExpect(jsonPath("$[0].action").value("DISCONNECTED"));
    }

    @Test void failureRequiresExplicitRiskAcknowledgmentAndBackoffBeforeRetry() throws Exception {
        String tenant = "console-retry"; connect(tenant); mapping(tenant, true);
        doThrow(new IllegalStateException("sensitive upstream body")).doNothing().when(port).syncInteraction(any());
        String path = base(tenant) + "/integrations/connections/crm/sync-jobs";
        String response = mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(payload("request-retry")))
                .andExpect(jsonPath("$.status").value("FAILED")).andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("sensitive upstream body");
        String id = mapper.readTree(response).path("id").asText();
        mvc.perform(post(path + "/" + id + "/retry").contentType(MediaType.APPLICATION_JSON).content("{\"confirmed\":true}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(path + "/" + id + "/retry").contentType(MediaType.APPLICATION_JSON).content("{\"confirmed\":true,\"acknowledgeDuplicateRisk\":true}"))
                .andExpect(status().isTooManyRequests());
        jdbc.update("UPDATE integration_console_sync_job SET next_attempt_at=? WHERE id=?", java.sql.Timestamp.from(Instant.now().minusSeconds(1)), id);
        mvc.perform(post(path + "/" + id + "/retry").contentType(MediaType.APPLICATION_JSON).content("{\"confirmed\":true,\"acknowledgeDuplicateRisk\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCEEDED")).andExpect(jsonPath("$.attempts").value(2));
    }

    @Test void diagnosticsOnlyReadAndPersistLatencyAndLastSuccess() throws Exception {
        String tenant = "console-health"; connect(tenant);
        when(http.read(anyString(), anyMap())).thenReturn(200, 401);
        String path = base(tenant) + "/integrations/connections/crm/test";
        mvc.perform(post(path)).andExpect(jsonPath("$.status").value("HEALTHY"))
                .andExpect(jsonPath("$.readOnly").value(true)).andExpect(jsonPath("$.latencyMs").isNumber());
        mvc.perform(post(path)).andExpect(jsonPath("$.status").value("AUTH_FAILED"))
                .andExpect(jsonPath("$.lastSuccessfulAt").exists());
        mvc.perform(get(base(tenant) + "/integrations/connections"))
                .andExpect(jsonPath("$[0].diagnostic.status").value("AUTH_FAILED"))
                .andExpect(jsonPath("$[0].diagnostic.lastSuccessfulAt").exists());
        verifyNoInteractions(port);
        verify(http, times(2)).read(eq("https://api.hubapi.com/crm/v3/objects/contacts?limit=1&properties=phone"), anyMap());
    }

    @Test void arbitraryApiDomainCannotReceiveStoredCredentials() throws Exception {
        mvc.perform(put(base("console-url") + "/crm/connection").contentType(MediaType.APPLICATION_JSON)
                .content("{\"provider\":\"SALESFORCE\",\"accessToken\":\"secret\",\"apiDomain\":\"https://attacker.example\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(http);
    }

    @Test void oauthIsSessionTenantUserBoundPkceSingleUseAndEncrypted() throws Exception {
        String tenant = "console-oauth"; String redirect = "https://console.example/integrations";
        var session = new MockHttpSession();
        String path = base(tenant) + "/integrations/oauth/SALESFORCE";
        String start = mvc.perform(post(path + "/start").session(session).with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of("redirectUri", redirect, "confirmed", true))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String authorization = mapper.readTree(start).path("authorizationUrl").asText();
        Map<String, String> query = Arrays.stream(URI.create(authorization).getRawQuery().split("&"))
                .map(p -> p.split("=", 2)).collect(java.util.stream.Collectors.toMap(a -> a[0], a -> URLDecoder.decode(a[1], StandardCharsets.UTF_8)));
        assertThat(authorization).contains("code_challenge_method=S256").doesNotContain("test-sf-secret");
        String callback = mapper.writeValueAsString(Map.of("state", query.get("state"), "code", "authorization-code", "redirectUri", redirect));
        mvc.perform(post(base("other-tenant") + "/integrations/oauth/SALESFORCE/callback").session(session).with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON).content(callback)).andExpect(status().isBadRequest());
        mvc.perform(post(path + "/callback").session(session).with(user("bob"))
                .contentType(MediaType.APPLICATION_JSON).content(callback)).andExpect(status().isBadRequest());
        mvc.perform(post(path + "/callback").session(new MockHttpSession()).with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON).content(callback)).andExpect(status().isBadRequest());
        when(http.exchange(anyString(), anyMap())).thenReturn(mapper.readTree("{\"access_token\":\"oauth-sensitive-token\",\"refresh_token\":\"refresh-sensitive-token\",\"expires_in\":3600,\"instance_url\":\"https://acme.my.salesforce.com\"}"));
        String response = mvc.perform(post(path + "/callback").session(session).with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON).content(callback)).andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresAt").exists()).andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("oauth-sensitive-token", "refresh-sensitive-token");
        @SuppressWarnings("unchecked") ArgumentCaptor<Map<String, String>> form = ArgumentCaptor.forClass(Map.class);
        verify(http).exchange(eq("https://login.salesforce.com/services/oauth2/token"), form.capture());
        assertThat(IntegrationOAuthService.challenge(form.getValue().get("code_verifier"))).isEqualTo(query.get("code_challenge"));
        assertThat(form.getValue().get("client_secret")).isEqualTo("test-sf-secret");
        assertThat(jdbc.queryForObject("SELECT refresh_token FROM integration_console_state WHERE tenant_id=?", String.class, tenant))
                .startsWith("enc:v1:").doesNotContain("refresh-sensitive-token");
        mvc.perform(post(path + "/callback").session(session).with(user("alice"))
                .contentType(MediaType.APPLICATION_JSON).content(callback)).andExpect(status().isBadRequest());
        verify(http, times(1)).exchange(anyString(), anyMap());
    }

    @Test void oauthRequiresAuthenticatedActorAndAllowlistedRedirect() throws Exception {
        String path = base("console-oauth-reject") + "/integrations/oauth/SALESFORCE/start";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{\"redirectUri\":\"https://console.example/integrations\",\"confirmed\":true}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(path).with(user("alice")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"redirectUri\":\"https://attacker.example\",\"confirmed\":true}")).andExpect(status().isBadRequest());
        verifyNoInteractions(http);
    }
}
