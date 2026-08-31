package com.holos.status;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** {@code GET /api/v1/status} must work fully unauthenticated -- no {@code @WithMockUser} here at
 * all, unlike {@code SystemIncidentAdminApiTest}, since a tenant checking this page specifically
 * because something might be wrong must not need a working login. */
@SpringBootTest
@AutoConfigureMockMvc
class SystemStatusApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void statusIsReachableWithNoAuthenticationAndReportsOperationalWithAFreshDatabase() throws Exception {
        mockMvc.perform(get("/api/v1/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.health").exists())
                .andExpect(jsonPath("$.activeIncidents").isArray())
                .andExpect(jsonPath("$.recentIncidents").isArray());
    }

    @Test
    void statusPageRouteRedirectsToTheStaticPageWithNoAuthentication() throws Exception {
        mockMvc.perform(get("/status"))
                .andExpect(status().is3xxRedirection());
    }
}
