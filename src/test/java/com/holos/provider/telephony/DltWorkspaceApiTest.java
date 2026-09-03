package com.holos.provider.telephony;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class DltWorkspaceApiTest {
    private static final String TENANT = "dlt-workspace-" + UUID.randomUUID();

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper mapper;

    @BeforeAll
    static void encryptionKey() {
        System.setProperty("PROVIDER_CREDENTIAL_ENCRYPTION_KEY",
                Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Test
    void workspaceSupportsTheFullRegistrationOperationsLifecycle() throws Exception {
        String base = "/api/v1/tenants/" + TENANT + "/dlt-workspace";
        mockMvc.perform(post(base + "/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.ofEntries(
                                Map.entry("dltPlatform", "JIO_TRUECONNECT"),
                                Map.entry("companyName", "Holos Test Utilities"),
                                Map.entry("gstNumber", "22AAAAA0000A1Z5"),
                                Map.entry("panNumber", "AAAAA0000A"),
                                Map.entry("authorizedSignatoryName", "Anjali Rao"),
                                Map.entry("principalEntityId", "PE-10001"),
                                Map.entry("senderId", "HOLOST"),
                                Map.entry("templateId", "TPL-10001"),
                                Map.entry("templateText", "Hello {name}, your code is {code}"),
                                Map.entry("category", "SERVICE"),
                                Map.entry("provider", "HOLOS_GATEWAY"),
                                Map.entry("agentIds", List.of("support-agent")),
                                Map.entry("activate", false),
                                Map.entry("confirmed", true)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("TEMPLATE_APPROVED")));

        mockMvc.perform(get(base + "/resources/SENDER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status", is("APPROVED")));

        MvcResult importedTemplates = mockMvc.perform(get(base + "/resources/TEMPLATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].variables[0]", is("name")))
                .andExpect(jsonPath("$[0].variables[1]", is("code")))
                .andReturn();
        String importedTemplateId = mapper.readTree(importedTemplates.getResponse().getContentAsString()).get(0).get("id").asText();

        mockMvc.perform(put(base + "/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("values", Map.of("companyName", "Holos Test Utilities"), "expectedRevision", 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision", is(1)));
        mockMvc.perform(put(base + "/draft")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("values", Map.of("companyName", "Stale update"), "expectedRevision", 0))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title", is("Concurrent update conflict")));

        MvcResult created = mockMvc.perform(post(base + "/resources/TEMPLATE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "Payment reminder",
                                "senderId", "HOLOST",
                                "provider", "HOLOS_GATEWAY",
                                "category", "SERVICE",
                                "contentText", "Payment of {amount} is due on {date}",
                                "agentIds", List.of("collections-agent")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("DRAFT")))
                .andExpect(jsonPath("$.variables", hasSize(2)))
                .andReturn();
        JsonNode draft = mapper.readTree(created.getResponse().getContentAsString());
        String templateId = draft.get("id").asText();
        long revision = draft.get("revision").asLong();

        mockMvc.perform(put(base + "/resources/SENDER/" + templateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(resource("Payment reminder", "Payment of {amount} is due on {date}", revision))))
                .andExpect(status().isNotFound());

        JsonNode submitted = transition(base, templateId, "SUBMIT", null, null, revision);
        JsonNode rejected = transition(base, templateId, "REJECT", null, "Variable label did not match", submitted.get("revision").asLong());
        mockMvc.perform(put(base + "/resources/TEMPLATE/" + templateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(resource("Payment reminder v2", "Payment of {amount} is due by {date}", rejected.get("revision").asLong()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision", is((int) rejected.get("revision").asLong() + 1)));

        JsonNode edited = resource(base, templateId);
        JsonNode resubmitted = transition(base, templateId, "RESUBMIT", null, null, edited.get("revision").asLong());
        JsonNode approved = transition(base, templateId, "APPROVE", "TPL-20002", null, resubmitted.get("revision").asLong());
        org.junit.jupiter.api.Assertions.assertEquals("APPROVED", approved.get("status").asText());

        mockMvc.perform(post(base + "/template-preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("templateId", templateId,
                                "variables", Map.of("amount", "INR 1,250", "date", "10 September")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.renderedText", containsString("INR 1,250")))
                .andExpect(jsonPath("$.missingVariables", hasSize(0)))
                .andExpect(jsonPath("$.exactApprovedTemplateShape", is(true)));

        mockMvc.perform(post(base + "/readiness")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toPhoneNumber", "+919999999999", "templateId", importedTemplateId,
                                "variables", Map.of("name", "Priya", "code", "481921")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ready", is(false)))
                .andExpect(jsonPath("$.checks", hasSize(6)));
        mockMvc.perform(post(base + "/test-message")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("toPhoneNumber", "+919999999999", "templateId", importedTemplateId,
                                "variables", Map.of("name", "Priya", "code", "481921"), "confirmed", true))))
                .andExpect(status().isConflict());

        byte[] png = new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0};
        MockMultipartFile evidence = new MockMultipartFile("file", "approval.png", "image/png", png);
        MvcResult uploaded = mockMvc.perform(multipart(base + "/evidence")
                        .file(evidence).param("stepKey", "template-approval"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mediaType", is("image/png")))
                .andReturn();
        String evidenceId = mapper.readTree(uploaded.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(get(base + "/evidence/" + evidenceId + "/content"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(png));

        MvcResult reminder = mockMvc.perform(post(base + "/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("stepKey", "sender-approval",
                                "scheduledFor", Instant.now().plusSeconds(3600).toString(), "note", "Check carrier portal"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("PENDING")))
                .andReturn();
        String reminderId = mapper.readTree(reminder.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post(base + "/reminders/" + reminderId + "/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("COMPLETED")));

        mockMvc.perform(get(base + "/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(12))))
                .andExpect(jsonPath("$[?(@.action == 'EVIDENCE_DOWNLOADED')]", hasSize(1)));
    }

    private JsonNode transition(String base, String id, String action, String externalId,
                                String rejectionReason, long revision) throws Exception {
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("action", action);
        payload.put("externalId", externalId);
        payload.put("rejectionReason", rejectionReason);
        payload.put("confirmed", true);
        payload.put("expectedRevision", revision);
        MvcResult result = mockMvc.perform(post(base + "/resources/TEMPLATE/" + id + "/transition")
                        .contentType(MediaType.APPLICATION_JSON).content(json(payload)))
                .andExpect(status().isOk()).andReturn();
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode resource(String base, String id) throws Exception {
        JsonNode resources = mapper.readTree(mockMvc.perform(get(base + "/resources/TEMPLATE"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        for (JsonNode resource : resources) if (resource.get("id").asText().equals(id)) return resource;
        throw new AssertionError("Template not found: " + id);
    }

    private Map<String, Object> resource(String name, String content, long revision) {
        return Map.of("name", name, "senderId", "HOLOST", "provider", "HOLOS_GATEWAY",
                "category", "SERVICE", "contentText", content, "agentIds", List.of("collections-agent"),
                "expectedRevision", revision);
    }

    private String json(Object value) throws Exception {
        return mapper.writeValueAsString(value);
    }
}
