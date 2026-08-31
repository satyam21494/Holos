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
                        "We are investigating an increase in failed calls.", false, null));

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
                new CreateIncidentRequest("Should be rejected", SystemIncidentSeverity.MINOR, "n/a", false, null));
        mockMvc.perform(post("/api/v1/admin/status/incidents")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isForbidden());
    }

    @Test
    void anUnauthenticatedRequestToCreateIsDenied() throws Exception {
        String createBody = objectMapper.writeValueAsString(
                new CreateIncidentRequest("Should be rejected", SystemIncidentSeverity.MINOR, "n/a", false, null));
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

    @Test
    @WithMockUser(username = "ciso-anita", roles = "OPERATOR")
    void aCertInReportableIncidentGetsADraftAndCanBeMarkedReported() throws Exception {
        String createBody = objectMapper.writeValueAsString(
                new CreateIncidentRequest("Card data leak", SystemIncidentSeverity.CRITICAL,
                        "Investigating a possible data leak affecting card numbers.",
                        true, CertInIncidentCategory.DATA_LEAK));

        String createResponse = mockMvc.perform(post("/api/v1/admin/status/incidents")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.certInReportable").value(true))
                .andExpect(jsonPath("$.certInCategory").value("DATA_LEAK"))
                .andExpect(jsonPath("$.certInDeadline").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        long incidentId = objectMapper.readTree(createResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/admin/status/incidents/cert-in/overdue"))
                .andExpect(status().isOk());

        String draft = mockMvc.perform(get("/api/v1/admin/status/incidents/" + incidentId + "/cert-in/draft"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        org.assertj.core.api.Assertions.assertThat(draft)
                .contains("DRAFT")
                .contains(CertInIncidentCategory.DATA_LEAK.getOfficialDescription())
                .contains("incident@cert-in.org.in");

        String markReportedBody = objectMapper.writeValueAsString(new MarkCertInReportedRequest("CERT-IN-ACK-1"));
        mockMvc.perform(post("/api/v1/admin/status/incidents/" + incidentId + "/cert-in/mark-reported")
                        .contentType(MediaType.APPLICATION_JSON).content(markReportedBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.certInReportedAt").isNotEmpty());

        // Resolve so this CRITICAL incident doesn't keep the shared test database's health at
        // MAJOR_OUTAGE for every other test in this class that runs afterward.
        String resolveBody = objectMapper.writeValueAsString(
                new PostIncidentUpdateRequest(SystemIncidentStatus.RESOLVED, "Contained; no customer card data was exfiltrated."));
        mockMvc.perform(post("/api/v1/admin/status/incidents/" + incidentId + "/updates")
                        .contentType(MediaType.APPLICATION_JSON).content(resolveBody))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "OPERATOR")
    void requestingADraftForANonCertInReportableIncidentIsAConflict() throws Exception {
        String createBody = objectMapper.writeValueAsString(
                new CreateIncidentRequest("Routine blip", SystemIncidentSeverity.MINOR, "Minor latency spike.", false, null));
        String createResponse = mockMvc.perform(post("/api/v1/admin/status/incidents")
                        .contentType(MediaType.APPLICATION_JSON).content(createBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long incidentId = objectMapper.readTree(createResponse).get("id").asLong();

        mockMvc.perform(get("/api/v1/admin/status/incidents/" + incidentId + "/cert-in/draft"))
                .andExpect(status().isConflict());

        // Resolve so this incident doesn't keep the shared test database's health at
        // DEGRADED_PERFORMANCE for every other test in this class that runs afterward.
        String resolveBody = objectMapper.writeValueAsString(
                new PostIncidentUpdateRequest(SystemIncidentStatus.RESOLVED, "Latency back to normal."));
        mockMvc.perform(post("/api/v1/admin/status/incidents/" + incidentId + "/updates")
                        .contentType(MediaType.APPLICATION_JSON).content(resolveBody))
                .andExpect(status().isOk());
    }
}
