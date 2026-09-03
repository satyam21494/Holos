package com.holos.postcall;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PostCallSchemaEditingApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test void schemasCanBeCreatedEditedDisabledAndReadWithoutLosingNewValidationFields() throws Exception {
        String base = "/api/v1/tenants/schema-edit-" + UUID.randomUUID() + "/post-call-analysis/schemas";
        var fields = List.of(Map.of("key", "score", "label", "Score", "type", "NUMBER", "required", true,
                "constraints", Map.of("minimum", 0, "maximum", 10)));
        mvc.perform(post(base).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(
                Map.of("name", "quality", "description", "Quality", "fields", fields, "webhookUrl", "https://api.example.com/results"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fields[0].required").value(true));
        mvc.perform(put(base + "/quality").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(
                Map.of("description", "Updated", "fields", fields, "enabled", false))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false)).andExpect(jsonPath("$.webhookUrl").isEmpty());
        mvc.perform(get(base + "/quality")).andExpect(status().isOk()).andExpect(jsonPath("$.fields[0].constraints.maximum").value(10.0));
        mvc.perform(put("/api/v1/tenants/other/post-call-analysis/schemas/quality").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("fields", fields)))).andExpect(status().isNotFound());
    }
    @Test void invalidSchemaOrWebhookNeverCreatesPartialRowsAndLegacyFieldsStillWork() throws Exception {
        String base = "/api/v1/tenants/schema-guard-" + UUID.randomUUID() + "/post-call-analysis/schemas";
        var fields = List.of(Map.of("key", "outcome", "label", "Outcome", "type", "TEXT", "options", List.of()));
        mvc.perform(post(base).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(
                Map.of("name", "quality", "fields", fields, "webhookUrl", "http://127.0.0.1/private")))).andExpect(status().isBadRequest());
        mvc.perform(get(base)).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post(base).contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(
                Map.of("name", "quality", "fields", fields)))).andExpect(status().isCreated()).andExpect(jsonPath("$.fields[0].required").value(false));
        mvc.perform(put(base + "/quality").contentType(MediaType.APPLICATION_JSON).content("""
                {"fields":[{"key":"text","label":"Text","type":"TEXT","constraints":{"minimum":5}}]}
                """)).andExpect(status().isBadRequest());
    }
}
