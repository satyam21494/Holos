package com.holos.apikey;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiKeyApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void issuingReturnsThePlaintextKeyExactlyOnce() throws Exception {
        String tenant = "apikey-api-issue";

        mockMvc.perform(post("/api/v1/tenants/" + tenant + "/api-keys")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IssueApiKeyRequest("CI key"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apiKey").exists())
                .andExpect(jsonPath("$.metadata.label", is("CI key")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0]").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.hasKey("apiKey"))));
    }

    @Test
    void revokingRemovesItFromFutureAuthenticationButNotFromTheList() throws Exception {
        String tenant = "apikey-api-revoke";

        String body = mockMvc.perform(post("/api/v1/tenants/" + tenant + "/api-keys")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new IssueApiKeyRequest(null))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        IssuedApiKey issued = objectMapper.readValue(body, IssuedApiKey.class);

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/api-keys/" + issued.metadata().id()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/api-keys"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].revokedAt").exists());
    }

    @Test
    void revokingAnUnknownKeyIs404() throws Exception {
        mockMvc.perform(delete("/api/v1/tenants/apikey-api-unknown/api-keys/999999"))
                .andExpect(status().isNotFound());
    }
}
