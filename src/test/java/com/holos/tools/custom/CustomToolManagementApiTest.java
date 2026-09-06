package com.holos.tools.custom;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.agent.AgentDefinition;
import com.holos.agent.AgentDefinitionRepository;
import com.holos.agent.AgentVersion;
import com.holos.agent.AgentVersionRepository;
import com.holos.agent.AgentVersionStatus;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CustomToolManagementApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;
    @Autowired CustomToolDefinitionService definitions;
    @Autowired CustomToolExecutionService execution;
    @Autowired AgentDefinitionRepository agents;
    @Autowired AgentVersionRepository versions;
    @MockBean WebhookToolInvoker invoker;
    private String base;
    private String tenant;
    private static String priorKey;
    @BeforeAll static void encryption() {
        priorKey = System.getProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY");
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", java.util.Base64.getEncoder().encodeToString(new byte[32]));
    }
    @AfterAll static void restore() {
        if (priorKey == null) System.clearProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY");
        else System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY", priorKey);
    }
    @BeforeEach void setup() throws Exception {
        tenant = "tool-mgmt-" + UUID.randomUUID(); base = "/api/v1/tenants/" + tenant + "/custom-tools";
        var body = edit(null);
        body.put("toolName", "lookup");
        mvc.perform(post(base).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body))).andExpect(status().isCreated());
    }
    private java.util.Map<String,Object> edit(String credential) {
        var r = new java.util.LinkedHashMap<String,Object>();
        r.put("description", "Lookup"); r.put("endpointUrl", "https://api.example.com/lookup");
        r.put("requestSchemaJson", "{\"type\":\"object\",\"required\":[\"name\"],\"properties\":{\"name\":{\"type\":\"string\"}}}");
        r.put("responseSchemaJson", "{\"type\":\"object\",\"required\":[\"ok\"]}");
        r.put("authLevel", "NONE"); r.put("piiClass", "NONE"); r.put("idempotency", "READ_ONLY");
        r.put("timeoutMs", 2000); r.put("maxAttempts", 2); r.put("confirmationRequired", false); r.put("credentialId", credential);
        return r;
    }
    private String credential() throws Exception {
        var body = Map.of("name", "API secret", "authType", "BEARER", "secret", "vault-secret-value",
                "allowedToolNames", java.util.List.of("lookup"), "allowedOrigin", "https://api.example.com");
        String response = mvc.perform(post(base + "/credentials").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body))).andExpect(status().isCreated()).andExpect(jsonPath("$.secret").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("vault-secret-value");
        return mapper.readTree(response).get("credentialId").asText();
    }
    @Test void vaultIsEncryptedScopedRotatableAndUsedByRuntimeAndTests() throws Exception {
        String id = credential();
        assertThat(jdbc.queryForObject("select encrypted_secret from custom_tool_credential where credential_id=?", String.class, id))
                .startsWith("enc:v1:").doesNotContain("vault-secret-value");
        var edit = edit(id);
        mvc.perform(put(base + "/lookup").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(edit)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.credentialId").value(id)).andExpect(jsonPath("$.revision").value(1));
        when(invoker.invoke(anyString(), anyString(), any(Duration.class), anyMap()))
                .thenReturn(new WebhookToolResult(200, "{\"ok\":true,\"echo\":\"vault-secret-value\"}"));
        String result = mvc.perform(post(base + "/lookup/test").contentType(MediaType.APPLICATION_JSON)
                .content("{\"params\":{\"name\":\"private-customer-data\"},\"authorized\":true,\"confirmed\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andReturn().getResponse().getContentAsString();
        assertThat(result).doesNotContain("vault-secret-value", "private-customer-data");
        verify(invoker).invoke(eq("https://api.example.com/lookup"), anyString(), any(Duration.class), eq(Map.of("Authorization", "Bearer vault-secret-value")));
        String executionId = mapper.readTree(result).get("executionId").asText();
        mvc.perform(get(base + "/activity").param("q", "lookup").param("status", "SUCCEEDED").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].executionId").value(executionId));
        mvc.perform(get("/api/v1/tenants/other/custom-tools/activity/" + executionId)).andExpect(status().isNotFound());
        mvc.perform(delete(base + "/credentials/" + id)).andExpect(status().isConflict());
        var rotation = Map.of("name", "Rotated", "authType", "BEARER", "secret", "rotated-secret",
                "allowedToolNames", java.util.List.of("lookup"), "allowedOrigin", "https://api.example.com");
        mvc.perform(put(base + "/credentials/" + id).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(rotation)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.secret").doesNotExist());
        var session = new com.holos.domain.CallSession("runtime-test", "test", tenant);
        var runtime = execution.execute(session, com.holos.industry.IndustryType.FINANCIAL_SERVICES, "lookup", Map.of("name", "value"));
        assertThat(runtime.success()).isTrue();
        verify(invoker).invoke(anyString(), anyString(), any(Duration.class), eq(Map.of("Authorization", "Bearer rotated-secret")));
        mvc.perform(delete(base + "/credentials/" + id).param("confirm", "true")).andExpect(status().isNoContent());
        assertThat(execution.execute(session, com.holos.industry.IndustryType.FINANCIAL_SERVICES, "lookup", Map.of("name", "value")).executed()).isFalse();
    }
    @Test void scopeCrossTenantAndOptimisticEditGuardsAreEnforced() throws Exception {
        String id = credential();
        var body = edit(id); body.put("endpointUrl", "https://other.example.com/lookup");
        mvc.perform(put(base + "/lookup").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body))).andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/tenants/other/custom-tools/credentials/" + id).contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("name", "Other", "authType", "BEARER", "allowedToolNames", java.util.List.of("lookup"), "allowedOrigin", "https://api.example.com"))))
                .andExpect(status().isNotFound());
        body = edit(null); body.put("expectedRevision", 123);
        mvc.perform(put(base + "/lookup").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body))).andExpect(status().isConflict());
        body = edit(null); body.put("endpointUrl", "http://127.0.0.1/private");
        mvc.perform(put(base + "/lookup").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body))).andExpect(status().isBadRequest());
    }
    @Test void testsRequireExplicitConsentAndDoNotFabricateCustomerVerification() throws Exception {
        mvc.perform(post(base + "/lookup/test").contentType(MediaType.APPLICATION_JSON).content("{\"params\":{}}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(base + "/lookup/test").contentType(MediaType.APPLICATION_JSON).content("{\"params\":{},\"authorized\":true,\"confirmed\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATION_FAILED"));
        var body = edit(null); body.put("authLevel", "VERIFIED");
        mvc.perform(put(base + "/lookup").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(body))).andExpect(status().isOk());
        mvc.perform(post(base + "/lookup/test").contentType(MediaType.APPLICATION_JSON).content("{\"params\":{},\"authorized\":true,\"confirmed\":true}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(invoker);
    }
    @Test void dependenciesAreReportedAndRequireConfirmationBeforeDisable() throws Exception {
        var agent = agents.save(new AgentDefinition(tenant, "Service agent", "financial-services"));
        var constructor = AgentVersion.class.getDeclaredConstructor(); constructor.setAccessible(true);
        var version = constructor.newInstance();
        ReflectionTestUtils.setField(version, "versionId", "aver_" + UUID.randomUUID());
        ReflectionTestUtils.setField(version, "agentDefinition", agent);
        ReflectionTestUtils.setField(version, "versionNumber", 1);
        ReflectionTestUtils.setField(version, "status", AgentVersionStatus.DRAFT);
        ReflectionTestUtils.setField(version, "agentType", com.holos.agent.AgentType.CONVERSATION_FLOW);
        ReflectionTestUtils.setField(version, "graphJson", "{\"nodes\":[{\"id\":\"node1\",\"toolName\":\"lookup\"}]}");
        // Both NOT NULL at the DB level (AgentVersion's real constructors always supply them);
        // the no-arg reflection path used here has to set them by hand too.
        ReflectionTestUtils.setField(version, "toolBindingsJson", "[]");
        ReflectionTestUtils.setField(version, "knowledgeBaseRefsJson", "[]");
        versions.saveAndFlush(version);
        mvc.perform(get(base + "/lookup/dependencies")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nodeId").value("node1"));
        mvc.perform(delete(base + "/lookup")).andExpect(status().isConflict()).andExpect(jsonPath("$.dependencies[0].agentId").value(agent.getAgentId()));
        mvc.perform(delete(base + "/lookup").param("confirm", "true")).andExpect(status().isNoContent());
        assertThat(definitions.require(tenant, "lookup").isEnabled()).isFalse();
    }
}
