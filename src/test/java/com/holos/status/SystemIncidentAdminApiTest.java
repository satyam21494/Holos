package com.holos.status;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** {@code @WithMockUser(roles = ...)} required despite {@code agent.security.enabled=false} in the
 * test profile -- that flag only relaxes the HTTP-level filter chain, not the separate
 * {@code @PreAuthorize} method-security layer, the same real gap {@code ComplianceApiTest}/
 * {@code BillingReconciliationApiTest} already document for their own admin endpoints. */
@SpringBootTest
@AutoConfigureMockMvc
class SystemIncidentAdminApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(username = "ops-priya", roles = "OPERATOR")
    void creatingThenUpdatingAnIncidentRoundTripsThroughTheRealEndpointsAndShowsUpInPublicStatus() throws Exception {
        String createBody = objectMapper.writeValueAsString(
                new CreateIncidentRequest("Elevated call failure rate", SystemIncidentSeverity.MAJOR,
                        "We are investigating an increase in failed calls."));

        String createResponse = mockMvc.perform(post("/api/v1/admin/status/incidents")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INVESTIGATING"))
                .andExpect(jsonPath("$.severity").value("MAJOR"))
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(createResponse);
        long incidentId = created.get("id").asLong();

        mockMvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").value("DEGRADED_PERFORMANCE"))
                .andExpect(jsonPath("$.activeIncidents[?(@.id == " + incidentId + ")]").exists());

        String updateBody = objectMapper.writeValueAsString(
                new PostIncidentUpdateRequest(SystemIncidentStatus.RESOLVED, "Fully resolved; root cause was a provider blip."));
        mockMvc.perform(post("/api/v1/admin/status/incidents/" + incidentId + "/updates")
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.updates.length()").value(2));

        mockMvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").value("OPERATIONAL"))
                .andExpect(jsonPath("$.activeIncidents").isEmpty())
                .andExpect(jsonPath("$.recentIncidents[?(@.id == " + incidentId + ")]").exists());
    }

    @Test
    @WithMockUser(roles = "AUDITOR")
    void anAuditorCanListButNotCreate() throws Exception {
        mockMvc.perform(get("/api/v1/admin/status/incidents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(0)));

        String createBody = objectMapper.writeValueAsString(
                new CreateIncidentRequest("Should be rejected", SystemIncidentSeverity.MINOR, "n/a"));
        mockMvc.perform(post("/api/v1/admin/status/incidents")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void anUnauthenticatedRequestToCreateIsDenied() throws Exception {
        String createBody = objectMapper.writeValueAsString(
                new CreateIncidentRequest("Should be rejected", SystemIncidentSeverity.MINOR, "n/a"));
        mockMvc.perform(post("/api/v1/admin/status/incidents")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "OPERATOR")
    void postingAnUpdateToAnUnknownIncidentIs404() throws Exception {
        String updateBody = objectMapper.writeValueAsString(
                new PostIncidentUpdateRequest(SystemIncidentStatus.IDENTIFIED, "..."));
        mockMvc.perform(post("/api/v1/admin/status/incidents/999999/updates")
                        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isNotFound());
    }
}
