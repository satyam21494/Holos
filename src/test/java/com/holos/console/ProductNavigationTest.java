package com.holos.console;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Every real page a signed-in user can reach was, until this change, only reachable by six of
 * them — settings.html and integrations.html had no way to the agent builder or API reference,
 * dashboard.html and graph-editor.html had no way to any tenant page at all, and three separate
 * pages called the staff dashboard "Operations", the same label the real {@code /operations}
 * tenant page uses. Nothing here is about styling; it is about every link resolving to the page
 * its label promises.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProductNavigationTest {

    /**
     * The nine destinations every tenant-facing product page must offer. Deliberately excludes
     * {@code /admin/dashboard}: that is the staff surface, not something a tenant needs a way
     * back to from every page.
     */
    private static final Set<String> TENANT_DESTINATIONS = Set.of(
            "/console", "/knowledge", "/operations", "/sms-registration",
            "/integrations", "/settings", "/graph-editor.html", "/voice/demo", "/api-docs.html"
    );

    private static final List<String> TENANT_PAGES = List.of(
            "/console.html", "/knowledge.html", "/operations.html", "/sms-registration.html",
            "/settings.html", "/integrations.html"
    );

    /** The same nine, plus the staff dashboard these pages previously omitted entirely. */
    private static final List<String> STAFF_PAGES = List.of(
            "/dashboard.html", "/graph-editor.html", "/voice-demo.html"
    );

    private static final Pattern HREF = Pattern.compile("href=\"(/[^\"]*)\"");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void everyTenantPageLinksToEveryOtherTenantDestination() throws Exception {
        for (String page : TENANT_PAGES) {
            Set<String> hrefs = hrefsOn(page);
            assertThat(hrefs)
                    .as("%s must link to every tenant destination -- settings.html and "
                            + "integrations.html previously stopped at six of the nine", page)
                    .containsAll(TENANT_DESTINATIONS);
        }
    }

    @Test
    void everyStaffPageLinksToEveryTenantDestinationAndBackToTheStaffDashboard() throws Exception {
        for (String page : STAFF_PAGES) {
            Set<String> hrefs = hrefsOn(page);
            assertThat(hrefs)
                    .as("%s must link to every tenant destination -- previously it linked to none", page)
                    .containsAll(TENANT_DESTINATIONS);
            assertThat(hrefs)
                    .as("%s must link back to the staff dashboard", page)
                    .contains("/admin/dashboard");
        }
    }

    /**
     * The bug this guards: three pages named the staff dashboard "Operations" -- the exact label
     * the real, different {@code /operations} tenant page uses. A page is free to link to
     * {@code /admin/dashboard}, but never under that name once a genuine Operations page exists.
     */
    @Test
    void nothingCallsTheStaffDashboardOperations() throws Exception {
        for (String page : List.of("/dashboard.html", "/graph-editor.html", "/voice-demo.html", "/api-docs.html")) {
            String html = renderPage(page);
            assertThat(html)
                    .as("%s must not label /admin/dashboard \"Operations\"", page)
                    .doesNotContainPattern(Pattern.compile(
                            "href=\"/admin/dashboard\"[^>]*>(?:(?!</a>).)*Operations(?:(?!</a>).)*</a>",
                            Pattern.DOTALL));
        }
    }

    /**
     * Asserts on "Operations" rather than the full "Operations — Holos" title: static resources
     * here are served with no charset on Content-Type, so MockMvc decodes the response as
     * ISO-8859-1 and the em dash comes back mangled -- a real, separate gap (browsers only get it
     * right because they additionally honour the in-document {@code <meta charset>}), but not the
     * one this test exists to catch.
     */
    @Test
    void theStaffDashboardNoLongerSharesItsTitleWithTheRealOperationsPage() throws Exception {
        assertThat(renderPage("/dashboard.html")).contains("<title>Holos Dashboard</title>");
        assertThat(renderPage("/operations.html")).containsPattern("<title>Operations .{1,3} Holos</title>");
    }

    private Set<String> hrefsOn(String page) throws Exception {
        String html = renderPage(page);
        Set<String> hrefs = new LinkedHashSet<>();
        Matcher matcher = HREF.matcher(html);
        while (matcher.find()) {
            hrefs.add(matcher.group(1));
        }
        return hrefs;
    }

    private String renderPage(String page) throws Exception {
        return mockMvc.perform(get(page).with(
                        SecurityMockMvcRequestPostProcessors.user("admin").roles(
                                "PLATFORM_ADMIN", "TENANT_ADMIN", "AGENT_DESIGNER",
                                "ADMIN", "OPERATOR", "AUDITOR")))
                .andReturn().getResponse().getContentAsString();
    }
}
