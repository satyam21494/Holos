package com.holos.tools.custom;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The custom-tool REST surface. Before this controller existed the whole feature — table, service,
 * invoker, executor — was unreachable over HTTP, so these are the first tests that exercise it the
 * way a tenant actually would.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CustomToolApiTest {

    @Autowired
    private MockMvc mockMvc;

    private String body(String toolName, String endpoint) {
        return """
                {
                  "toolName": "%s",
                  "description": "Look up a policy in our own system",
                  "industries": ["UTILITIES"],
                  "endpointUrl": "%s",
                  "requestSchemaJson": "{\\"type\\":\\"object\\"}",
                  "authLevel": "NONE",
                  "piiClass": "NONE",
                  "idempotency": "READ_ONLY",
                  "confirmationRequired": false,
                  "timeoutMs": 2000,
                  "maxAttempts": 2
                }
                """.formatted(toolName, endpoint);
    }

    @Test
    void registersListsAndDisablesATool() throws Exception {
        String tenant = "custom-tool-api-lifecycle";

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/custom-tools")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("policy_lookup", "https://api.example.com/policy")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customToolId", containsString("ctool_")))
                .andExpect(jsonPath("$.toolName", is("policy_lookup")))
                .andExpect(jsonPath("$.enabled", is(true)));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/custom-tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].toolName", is("policy_lookup")));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/custom-tools/policy_lookup"))
                .andExpect(status().isNoContent());

        // Disabled, not deleted — the row survives so historical transcripts still resolve.
        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/custom-tools"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].enabled", is(false)));
    }

    /** The service's SSRF guard, reachable over HTTP for the first time: a tenant must not be able
     * to point the platform at an internal address it would then call on their behalf. */
    @Test
    void aPrivateEndpointIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/tenants/custom-tool-api-ssrf/custom-tools")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("internal_probe", "http://127.0.0.1:8080/actuator")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aToolNameIsUniquePerTenant() throws Exception {
        String tenant = "custom-tool-api-duplicate";
        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/custom-tools")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("policy_lookup", "https://api.example.com/policy")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/custom-tools")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("policy_lookup", "https://api.example.com/other")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("already declared")));
    }

    @Test
    void anOutOfRangeTimeoutIsRejectedByValidation() throws Exception {
        String payload = body("slow_tool", "https://api.example.com/slow")
                .replace("\"timeoutMs\": 2000", "\"timeoutMs\": 600000");

        mockMvc.perform(post("/api/v1/tenants/custom-tool-api-timeout/custom-tools")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
    }
}
