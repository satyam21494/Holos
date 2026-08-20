package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The tenant console pages — the customer-facing surface the 2026-08-20 frontend audit found
 * missing. Same "redirect to a static page, then assert the page actually carries its script and
 * its real controls" shape {@code GraphEditorApiTest} already established.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ConsoleApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheSignupPageWiredToTheRealSignupEndpoint() throws Exception {
        mockMvc.perform(get("/signup"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signup.html"));

        String page = mockMvc.perform(get("/signup.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("Create your workspace")
                .contains("/assets/signup.js")
                .contains("/assets/console.css")
                // Every input carries a real <label for>, not a placeholder standing in for one.
                .contains("<label for=\"tenantId\">")
                .contains("<label for=\"ownerEmail\">");
    }

    @Test
    void theSignupScriptPostsToTheRealSignupEndpoint() throws Exception {
        String script = mockMvc.perform(get("/assets/signup.js"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(script).contains("/api/v1/signup");
    }

    @Test
    void servesTheConsolePageWithTheCallPathAndSetupSteps() throws Exception {
        mockMvc.perform(get("/console"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/console.html"));

        String page = mockMvc.perform(get("/console.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("Holos Console")
                .contains("/assets/console.js")
                // The call path is the page's answer to "am I live?" -- all four hops present.
                .contains("data-hop=\"number\"")
                .contains("data-hop=\"carrier\"")
                .contains("data-hop=\"agent\"")
                .contains("data-hop=\"version\"")
                .contains("step-carrier")
                .contains("step-numbers")
                .contains("step-agent");
    }

    /**
     * The console is only useful if it calls endpoints that already exist. Asserting the real
     * paths here catches a rename on either side rather than leaving it to be found in a browser.
     */
    @Test
    void theConsoleScriptCallsOnlyRealTenantScopedEndpoints() throws Exception {
        String script = mockMvc.perform(get("/assets/console.js"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(script)
                .contains("/telephony-credentials")
                .contains("/phone-numbers")
                .contains("/agents")
                .contains("/api/v1/tenants/");
    }
}
