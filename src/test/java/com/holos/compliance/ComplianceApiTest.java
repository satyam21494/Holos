package com.holos.compliance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.domain.CallSession;
import com.holos.sessions.DurableCallSessionPersistence;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** The real wire contract for the two new legal-hold endpoints -- same "redirect to a real service,
 * seed real, assert real" discipline the rest of this codebase's API tests already follow.
 * {@code @WithMockUser(roles = "ADMIN")} is required despite {@code agent.security.enabled=false}
 * in the test profile: that flag only relaxes the HTTP-level {@code SecurityFilterChain}, not the
 * separate {@code @PreAuthorize} method-security layer these endpoints are gated by -- with no
 * authenticated principal at all, {@code hasRole('ADMIN')} denies with 403 regardless, the same
 * real gap {@code SecurityConfigTest} already works around for its own {@code @PreAuthorize}
 * assertions. */
@SpringBootTest
@AutoConfigureMockMvc
class ComplianceApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DurableCallSessionPersistence persistence;

    @Test
    @WithMockUser(username = "auditor-priya", roles = "ADMIN")
    void placingThenReleasingALegalHoldRoundTripsThroughTheRealEndpoints() throws Exception {
        CallSession session = new CallSession("compliance-api-hold", "+15550001111");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());

        // "attacker-supplied-name" is a deliberately wrong fallback -- AuthenticatedActor must
        // prefer the real authenticated principal ("auditor-priya") over it, the same "the client
        // never gets to name the actor when a real one exists" discipline this codebase already
        // enforces for agent-version promotion/live-call takeover.
        mockMvc.perform(put("/api/v1/admin/compliance/legal-hold")
                        .param("sessionId", "compliance-api-hold")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PlaceLegalHoldRequest("Fraud investigation, case #99", "attacker-supplied-name"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("compliance-api-hold"))
                .andExpect(jsonPath("$.legalHold").value(true))
                .andExpect(jsonPath("$.reason").value("Fraud investigation, case #99"))
                .andExpect(jsonPath("$.setBy").value("auditor-priya"));

        mockMvc.perform(delete("/api/v1/admin/compliance/legal-hold")
                        .param("sessionId", "compliance-api-hold")
                        .param("releasedBy", "attacker-supplied-name"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legalHold").value(false))
                .andExpect(jsonPath("$.releasedBy").value("auditor-priya"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void placingALegalHoldWithABlankReasonIsRejected() throws Exception {
        CallSession session = new CallSession("compliance-api-hold-invalid", "+15550002222");
        persistence.saveActive(session);
        persistence.complete(session, Instant.now());

        mockMvc.perform(put("/api/v1/admin/compliance/legal-hold")
                        .param("sessionId", "compliance-api-hold-invalid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlaceLegalHoldRequest("", "auditor-api"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void placingALegalHoldOnAnUnknownSessionIs404() throws Exception {
        mockMvc.perform(put("/api/v1/admin/compliance/legal-hold")
                        .param("sessionId", "compliance-api-hold-never-existed")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PlaceLegalHoldRequest("reason", "actor"))))
                .andExpect(status().isNotFound());
    }
}
