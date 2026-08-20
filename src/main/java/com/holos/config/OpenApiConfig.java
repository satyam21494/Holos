package com.holos.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BASIC_AUTH_SCHEME = "basicAuth";

    /**
     * Declares the one auth mode this app's own {@code SecurityConfig} actually enforces by
     * default (HTTP Basic against the built-in demo accounts) so a generated client knows how to
     * authenticate at all — without a declared security scheme here, springdoc emits no
     * {@code securitySchemes}/{@code security} block (Spring Security's filters are invisible to
     * springdoc's introspection), and every generated SDK method silently drops any
     * username/password a caller configures, since there is nothing in the spec telling it where
     * to put them. Confirmed as a real defect, not a hypothetical one: the first Node SDK smoke
     * test against the live app failed with a bare 401 before this was added.
     *
     * <p>Basic Auth against the demo accounts is genuinely what this environment supports today,
     * not a stand-in for the tenant API-key/OAuth2 bearer path a real external integrator would use
     * in production (see {@code TenantAccessResolver}) — that path exists in {@code SecurityConfig}
     * but has no springdoc-visible scheme of its own yet, a real, separate gap named here rather
     * than silently left undocumented.
     */
    @Bean
    OpenAPI bankVoiceAgentOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Holos API")
                        .version("0.1.0")
                        .description("Core backend APIs for a real-time AI voice-agent platform.")
                        .contact(new Contact().name("Holos"))
                        .license(new License().name("Private demo project")))
                .schemaRequirement(BASIC_AUTH_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("basic"))
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH_SCHEME));
    }

    /**
     * The customer-facing subset of this codebase's real API, exposed at {@code /api-docs/public}
     * — the spec Stage 8's Node/Python SDKs generate from, not the unscoped default group (which
     * springdoc still serves at {@code /api-docs} and includes every internal route: admin
     * dashboards, AI QA, compliance exports, the browser-demo call flow, and so on, none of which a
     * third-party integrator should be handed a typed client method for).
     *
     * <p>Deliberately scoped to only the areas of the plan's own §9 sketch that actually exist as
     * real endpoints today — agents, calls (read-only; there is no public "place an outbound call"
     * endpoint yet, only the internal demo-call and campaign-dispatch paths), campaigns, and (as of
     * this slice) knowledge bases. §9 also names tenant-registered webhooks; that still has no REST
     * endpoint in this codebase, so it does not appear here — a real, named gap, not something this
     * spec pretends to cover.
     */
    @Bean
    GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("public")
                .pathsToMatch(
                        "/api/v1/tenants/*/agents/**",
                        "/api/v1/tenants/*/calls/**",
                        "/api/v1/tenants/*/campaigns/**",
                        "/api/v1/tenants/*/knowledge-bases/**"
                )
                .build();
    }
}
