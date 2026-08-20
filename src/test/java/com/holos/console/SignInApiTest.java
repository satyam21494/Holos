package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Interactive sign-in — the gap the console shipped with. Before this, the only way into a product
 * page was the browser's native Basic dialog against a built-in staff account, there was no way to
 * sign out at all, and no page could know which workspace it was looking at.
 */
@SpringBootTest(properties = {
        // The default test profile runs with security off, which would exercise the permit-all
        // chain and prove nothing about signing in.
        "agent.security.enabled=true",
        "agent.security.users.admin.username=admin",
        "agent.security.users.admin.password={noop}admin-pass"
})
@AutoConfigureMockMvc
class SignInApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void servesTheSignInPageWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/signin")).andExpect(status().isOk());

        String page = mockMvc.perform(get("/signin.html"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(page)
                .contains("/assets/signin.js")
                .contains("action=\"/signin\"")
                .contains("name=\"account\"")
                .contains("name=\"secret\"")
                // Both modes are on the page; a customer must not have to know they are a "tenant".
                .contains("data-signin-mode=\"workspace\"")
                .contains("data-signin-mode=\"platform\"");
    }

    /**
     * The whole reason {@code browserAwareAuthenticationEntryPoint} exists. A person typing a
     * console URL should land on the sign-in page, not face the browser's native credential dialog.
     */
    @Test
    void aBrowserNavigatingToAConsolePageIsSentToSignIn() throws Exception {
        mockMvc.perform(get("/console").header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/signin"));
    }

    /**
     * The other half of that entry point, and the one a mistake would quietly break: everything
     * that is not a browser navigation must still get the 401 and {@code WWW-Authenticate} it has
     * always got. An API client redirected to an HTML login page instead of being told it is
     * unauthenticated has no way to recover.
     */
    @Test
    void anApiClientStillGetsAChallengeRatherThanARedirect() throws Exception {
        mockMvc.perform(get("/api/v1/tenants/whoever/agents"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"Realm\""));

        // Explicitly asking for JSON is not a browser navigation either.
        mockMvc.perform(get("/api/v1/tenants/whoever/agents")
                        .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reportsNoSessionBeforeSigningIn() throws Exception {
        mockMvc.perform(get("/api/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void aBuiltInAccountSignsInAndIsReportedAsPlatformNotAWorkspace() throws Exception {
        MvcResult result = mockMvc.perform(post("/signin")
                        .param("account", "admin")
                        .param("secret", "admin-pass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/console"))
                .andReturn();

        HttpSession session = result.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/session").session((org.springframework.mock.web.MockHttpSession) session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.account").value("admin"))
                // A platform account may act across every workspace, so it has no single tenant.
                // The console keeps its picker for exactly this case.
                .andExpect(jsonPath("$.kind").value("platform"))
                .andExpect(jsonPath("$.tenantId").value(""));
    }

    /**
     * The point of the whole change: a signed-in workspace carries its tenant on the principal, so
     * the console stops asking the customer to type their own workspace id on every page.
     */
    @Test
    void aWorkspaceSignsInWithItsApiKeyAndTheSessionNamesTheTenant() throws Exception {
        String tenantId = "signin-demo-co";
        String apiKey = signUp(tenantId);

        MvcResult result = mockMvc.perform(post("/signin")
                        .param("account", tenantId)
                        .param("secret", apiKey))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/console"))
                .andReturn();

        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.kind").value("workspace"))
                .andExpect(jsonPath("$.tenantId").value(tenantId));

        // And that session actually reaches the tenant's own API, which is what makes the console
        // usable rather than merely logged in.
        mockMvc.perform(get("/api/v1/tenants/" + tenantId + "/agents").session(session))
                .andExpect(status().isOk());
    }

    @Test
    void aWorkspaceSessionCannotReachAnotherWorkspace() throws Exception {
        String mine = "signin-mine-co";
        String theirs = "signin-theirs-co";
        String apiKey = signUp(mine);
        signUp(theirs);

        MvcResult result = mockMvc.perform(post("/signin").param("account", mine).param("secret", apiKey))
                .andReturn();
        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);

        mockMvc.perform(get("/api/v1/tenants/" + theirs + "/agents").session(session))
                .andExpect(status().isForbidden());
    }

    @Test
    void aRealKeyNamedAgainstTheWrongWorkspaceIsRefused() throws Exception {
        String apiKey = signUp("signin-keyowner-co");
        signUp("signin-imposter-co");

        mockMvc.perform(post("/signin")
                        .param("account", "signin-imposter-co")
                        .param("secret", apiKey))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signin?error"));
    }

    @Test
    void aWrongSecretFailsToTheSignInPageRatherThanAnywhereUseful() throws Exception {
        mockMvc.perform(post("/signin").param("account", "admin").param("secret", "not-the-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signin?error"));

        mockMvc.perform(post("/signin").param("account", "nobody-at-all").param("secret", "whatever"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signin?error"));
    }

    @Test
    void signingOutEndsTheSession() throws Exception {
        MvcResult result = mockMvc.perform(post("/signin").param("account", "admin").param("secret", "admin-pass"))
                .andReturn();
        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) result.getRequest().getSession(false);

        // Accept: text/html because Spring answers a non-browser logout with 204 rather than a
        // redirect, and a redirect is what the console's sign-out form actually needs.
        mockMvc.perform(post("/signout").session(session)
                        .header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/signin?signedout"));

        assertThat(session.isInvalid()).isTrue();
    }

    /**
     * Signing out has to be a POST. A GET that ends your session is the kind of thing a link
     * prefetcher or a crawler triggers on your behalf.
     */
    @Test
    void signingOutIsNotSomethingALinkCanDo() throws Exception {
        MvcResult signedIn = mockMvc.perform(post("/signin")
                        .param("account", "admin").param("secret", "admin-pass"))
                .andReturn();
        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) signedIn.getRequest().getSession(false);

        mockMvc.perform(get("/signout").session(session)
                .header(HttpHeaders.ACCEPT, MediaType.TEXT_HTML_VALUE));

        assertThat(session.isInvalid())
                .as("a GET must not be able to end a session")
                .isFalse();
    }

    @Test
    void everyConsolePageOffersTheSignedInControl() throws Exception {
        for (String page : new String[] {
                "/console.html", "/knowledge.html", "/operations.html",
                "/sms-registration.html", "/settings.html", "/integrations.html"
        }) {
            String html = mockMvc.perform(get(page).with(
                            org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                                    .user("admin").roles("ADMIN")))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            assertThat(html)
                    .as("%s must load the session control", page)
                    .contains("/assets/session.js")
                    .contains("data-session-slot");
        }
    }

    private String signUp(String tenantId) throws Exception {
        String body = objectMapper.writeValueAsString(java.util.Map.of(
                "tenantId", tenantId,
                "displayName", "Sign In Demo",
                "industry", "UTILITIES",
                "ownerEmail", "owner@" + tenantId + ".example"
        ));
        String response = mockMvc.perform(post("/api/v1/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        return node.get("apiKey").asText();
    }
}
