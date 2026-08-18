package com.holos.security.rbac;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class TenantUserRoleApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void assigningThenListingThenRevokingRoundTrips() throws Exception {
        String tenant = "rbac-api-roundtrip";

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/roles/designer@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignTenantRoleRequest(TenantRole.AGENT_DESIGNER))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subject", is("designer@example.com")))
                .andExpect(jsonPath("$.role", is("AGENT_DESIGNER")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/v1/tenants/" + tenant + "/roles/designer@example.com"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void reassigningAnExistingSubjectUpdatesInPlace() throws Exception {
        String tenant = "rbac-api-reassign";
        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/roles/user@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignTenantRoleRequest(TenantRole.AGENT_DESIGNER))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/tenants/" + tenant + "/roles/user@example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AssignTenantRoleRequest(TenantRole.TENANT_ADMIN))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role", is("TENANT_ADMIN")));

        mockMvc.perform(get("/api/v1/tenants/" + tenant + "/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void revokingAnUnknownAssignmentIs404() throws Exception {
        mockMvc.perform(delete("/api/v1/tenants/rbac-api-unknown/roles/nobody@example.com"))
                .andExpect(status().isNotFound());
    }
}
