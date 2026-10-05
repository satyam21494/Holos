package com.holos.config;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The SDKs are generated from this document (served at /api-docs/public in the running app), so it has to actually render. A springdoc release that does
 * not match the Spring Boot in use fails here (it answered 500 with a NoSuchMethodError once, which went
 * unnoticed because nothing exercised it), and the generator needs OpenAPI 3.0, not 3.1.
 */
@SpringBootTest(properties = {
        "agent.security.enabled=true",
        "agent.security.users.admin.username=admin",
        "agent.security.users.admin.password={noop}admin-pass"
})
@AutoConfigureMockMvc
@org.springframework.test.context.TestPropertySource(properties = {
        // The test resources' application.yml replaces the main one, so the production path
        // (/api-docs) and the 3.0 setting are restated here; the assertion is on the rendered document.
        "springdoc.api-docs.path=/v3/api-docs",
        "springdoc.api-docs.version=openapi_3_0"
})
class OpenApiDocsTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void thePublicApiGroupRendersAsOpenApi30WithTheReleaseEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs/public").with(httpBasic("admin", "admin-pass")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi", startsWith("3.0")))
                .andExpect(jsonPath("$.paths['/api/v1/tenants/{tenantId}/agents/{agentId}/release-history']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/tenants/{tenantId}/agents/{agentId}/versions/{versionId}/reviews']").exists());
    }
}
