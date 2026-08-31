package com.holos.security;

import com.holos.apikey.ApiKeyLookup;
import com.holos.config.AgentProperties;
import com.holos.security.sso.TenantOidcClientRegistrationRepository;
import com.holos.security.sso.TenantRoleOidcUserService;
import com.holos.security.sso.TenantRoleSaml2AuthenticationConverter;
import com.holos.security.sso.TenantSamlRelyingPartyRegistrationRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.saml2.provider.service.authentication.OpenSaml4AuthenticationProvider;
import com.holos.security.login.WorkspaceApiKeyAuthenticationProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.DelegatingAuthenticationEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.www.BasicAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.http.MediaType;
import java.util.LinkedHashMap;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /**
     * Not {@code /login}: Spring Security owns that namespace for the SSO callbacks
     * ({@code /login/oauth2/code/**}, {@code /login/saml2/sso/**}), and {@link #ssoFilterChain}
     * already claims {@code /login/**} wholesale. A separate path avoids the collision instead of
     * negotiating with it.
     */
    private static final String SIGN_IN_PATH = "/signin";

    private final AgentProperties properties;
    private final ApiKeyLookup apiKeyLookup;
    private final WorkspaceApiKeyAuthenticationProvider workspaceApiKeyAuthenticationProvider;

    public SecurityConfig(
            AgentProperties properties,
            ApiKeyLookup apiKeyLookup,
            WorkspaceApiKeyAuthenticationProvider workspaceApiKeyAuthenticationProvider
    ) {
        this.properties = properties;
        this.apiKeyLookup = apiKeyLookup;
        this.workspaceApiKeyAuthenticationProvider = workspaceApiKeyAuthenticationProvider;
    }

    /**
     * Why the main chain stopped being {@link SessionCreationPolicy#STATELESS}.
     *
     * <p>The console pages and the API they call live on this one chain. A sign-in page that
     * created a session the API half of the chain then ignored would be worse than no sign-in page
     * at all: the customer would fill in a form to reach {@code /console}, and then the browser's
     * native Basic dialog would still pop up on the first {@code fetch}. So the session has to be
     * readable here, or the page cannot work.
     *
     * <p>{@code IF_REQUIRED} does not make anything stateful that was not already: an API key, a
     * bearer token, or a Basic header still authenticates on its own and never causes a session to
     * be created. Only an interactive sign-in does.
     *
     * <p>The tradeoff this does introduce is CSRF exposure — cookie-borne credentials are sent by
     * the browser automatically, which header-borne ones are not — and CSRF is disabled on this
     * chain (it always has been, for the webhook and API-key senders that cannot carry a token).
     * That is mitigated by the session cookie being {@code SameSite=Lax}, set in
     * {@code application.yml}, which stops other origins from riding it on state-changing requests.
     * Turning CSRF on properly is a larger change than a sign-in page should carry, and is called
     * out rather than assumed away.
     */
    /**
     * Built explicitly rather than left to auto-configuration, because the moment a second
     * {@link org.springframework.security.authentication.AuthenticationProvider} is registered on
     * the chain, Spring stops contributing the {@code DaoAuthenticationProvider} it would
     * otherwise derive from the {@link UserDetailsService} bean -- silently taking username and
     * password authentication away from every built-in account, Basic included. Naming both
     * providers here keeps that explicit.
     *
     * <p>Order matters: the built-in accounts are tried first, then the workspace API key. Neither
     * can shadow the other -- a username is not a workspace id -- but a workspace sign-in should
     * not pay a password hash comparison it can never satisfy.
     */
    private AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider builtInAccounts = new DaoAuthenticationProvider();
        builtInAccounts.setUserDetailsService(userDetailsService());
        builtInAccounts.setPasswordEncoder(PasswordEncoderFactories.createDelegatingPasswordEncoder());
        return new ProviderManager(builtInAccounts, workspaceApiKeyAuthenticationProvider);
    }

    private AuthenticationEntryPoint browserAwareAuthenticationEntryPoint() {
        LinkedHashMap<org.springframework.security.web.util.matcher.RequestMatcher, AuthenticationEntryPoint> entryPoints =
                new LinkedHashMap<>();
        // ignoredMediaTypes(ALL) is the load-bearing line. Without it any client sending
        // `Accept: */*` -- curl, MockMvc, most API clients -- matches TEXT_HTML and gets a 302 to
        // the sign-in page instead of the 401 it expects. Only a request that explicitly asks for
        // HTML (i.e. a browser navigating) should be redirected.
        MediaTypeRequestMatcher browser = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
        browser.setUseEquals(true);
        browser.setIgnoredMediaTypes(java.util.Set.of(MediaType.ALL));
        entryPoints.put(browser, new LoginUrlAuthenticationEntryPoint(SIGN_IN_PATH));

        BasicAuthenticationEntryPoint basic = new BasicAuthenticationEntryPoint();
        basic.setRealmName("Realm");
        basic.afterPropertiesSet();

        DelegatingAuthenticationEntryPoint delegating = new DelegatingAuthenticationEntryPoint(entryPoints);
        delegating.setDefaultEntryPoint(basic);
        return delegating;
    }

    /**
     * The SSO login flow (redirect to a tenant's IdP, get redirected back) is inherently a
     * browser, session-based interaction. It stays a genuinely separate
     * {@link SecurityFilterChain} because it owns a distinct set of paths and its own IdP-backed
     * providers, not because of session policy -- the main chain is now {@code IF_REQUIRED} too,
     * for the interactive sign-in at {@code /signin} (see
     * {@link #browserAwareAuthenticationEntryPoint()}). Matched only to the SSO-specific
     * paths, ordered before the main chain so those paths never fall through to it. Off by default
     * ({@code agent.security.sso.enabled=false}) like every other real provider integration in this
     * codebase -- when disabled, this bean does not exist at all, and {@code /oauth2/**}/
     * {@code /saml2/**}/{@code /login/**} simply fall through to the main chain's default-deny rule.
     */
    @Bean
    @Order(1)
    @ConditionalOnProperty(name = "agent.security.sso.enabled", havingValue = "true")
    SecurityFilterChain ssoFilterChain(
            HttpSecurity http,
            TenantOidcClientRegistrationRepository oidcClientRegistrationRepository,
            TenantSamlRelyingPartyRegistrationRepository samlRelyingPartyRegistrationRepository,
            TenantRoleOidcUserService tenantRoleOidcUserService,
            TenantRoleSaml2AuthenticationConverter tenantRoleSaml2AuthenticationConverter
    ) throws Exception {
        OpenSaml4AuthenticationProvider samlAuthenticationProvider = new OpenSaml4AuthenticationProvider();
        samlAuthenticationProvider.setResponseAuthenticationConverter(tenantRoleSaml2AuthenticationConverter);

        http
                .securityMatcher("/login/**", "/oauth2/**", "/saml2/**", "/sso/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/oauth2/authorization/**", "/login/oauth2/code/**").permitAll()
                        .requestMatchers("/saml2/authenticate/**", "/login/saml2/sso/**").permitAll()
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .clientRegistrationRepository(oidcClientRegistrationRepository)
                        .userInfoEndpoint(userInfo -> userInfo.oidcUserService(tenantRoleOidcUserService))
                        // SSO is a real customer login, not only a provider smoke test. The
                        // session endpoint resolves the registration id to the tenant so the
                        // console can load the correct workspace immediately after the callback.
                        .defaultSuccessUrl("/console", true)
                )
                .saml2Login(saml2 -> saml2
                        .relyingPartyRegistrationRepository(samlRelyingPartyRegistrationRepository)
                        .authenticationManager(new ProviderManager(samlAuthenticationProvider))
                        .defaultSuccessUrl("/console", true)
                );

        return http.build();
    }

    /**
     * A genuinely separate chain, the same reasoning as {@link #ssoFilterChain}: unlike Twilio's
     * {@code X-Twilio-Signature} or Exotel's own shared-secret header, LiveKit's webhook auth
     * (verified inside {@code LiveKitWebhookController} itself, via {@code WebhookReceiver}) is
     * carried in the standard {@code Authorization} header — the exact header
     * {@link org.springframework.security.web.authentication.www.BasicAuthenticationFilter}
     * intercepts on *every* request on the main chain, regardless of that path's own
     * {@code permitAll} rule, and fails with 401 before authorization is ever evaluated (found only
     * by sending a real signed webhook against a real running app with security enabled, not by
     * reading the config). Matching this path to its own chain with no {@code httpBasic} sidesteps
     * the collision entirely, the same way the SSO chain avoids weakening the main chain's session
     * policy rather than special-casing it. Always registered, not gated on
     * {@code agent.livekit.enabled} — when LiveKit is disabled the controller bean simply does not
     * exist, so a request here 404s the normal way instead of being a security concern.
     *
     * <p>Uses {@link AntPathRequestMatcher}, not the plain-string {@code securityMatcher} overload
     * every other chain here uses: that overload resolves to an MVC-aware matcher requiring a real
     * {@code HandlerMappingIntrospector} bean, which does not exist when the app boots with
     * {@code WebApplicationType.NONE} (see {@code ProviderCredentialsValidatorBootTest}) -- found
     * only by that boot test failing, not by reading the config. A single literal path needs
     * nothing MVC-aware to match correctly.
     */
    @Bean
    @Order(0)
    SecurityFilterChain liveKitWebhookFilterChain(HttpSecurity http) throws Exception {
        http
                .securityMatcher(new AntPathRequestMatcher("/voice/livekit/webhook"))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll());
        return http.build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AgentProperties.Security security = properties.getSecurity();
        if (!security.isEnabled()) {
            return http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll())
                    .build();
        }

        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .httpBasic(Customizer.withDefaults())
                // A browser gets the sign-in page; anything else keeps the 401 + WWW-Authenticate
                // it has always got, so curl, the API clients, and the webhook senders are unaffected.
                .authenticationManager(authenticationManager())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(browserAwareAuthenticationEntryPoint()))
                .formLogin(form -> form
                        .loginPage(SIGN_IN_PATH)
                        .loginProcessingUrl(SIGN_IN_PATH)
                        .usernameParameter("account")
                        .passwordParameter("secret")
                        .defaultSuccessUrl("/console", true)
                        .failureUrl(SIGN_IN_PATH + "?error")
                        .permitAll())
                .logout(logout -> logout
                        // Pinned to POST explicitly. CSRF is disabled on this chain, and with no
                        // CSRF token to require, Spring's LogoutFilter matches *any* method on the
                        // logout URL -- so a plain <a href="/signout"> would end the session, and
                        // so would anything that follows links on the user's behalf.
                        .logoutRequestMatcher(new AntPathRequestMatcher("/signout", "POST"))
                        .logoutSuccessUrl(SIGN_IN_PATH + "?signedout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())
                .addFilterBefore(
                        new ServiceApiKeyAuthenticationFilter(security, apiKeyLookup),
                        UsernamePasswordAuthenticationFilter.class
                )
                .authorizeHttpRequests(authorize -> authorize
                        // Container error dispatches must retain the controller's HTTP status.
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/health", "/actuator/health/**").permitAll()
                        // Self-serve tenant creation: deliberately unauthenticated, the same way any
                        // real signup endpoint is -- there is no principal to authenticate as before
                        // the tenant (and its first API key) exist yet.
                        .requestMatchers("/api/v1/signup").permitAll()
                        // Razorpay Standard Checkout: a checkout button is, by nature, something a
                        // not-yet-authenticated visitor clicks -- same reasoning as /api/v1/signup
                        // above. CheckoutController's own javadoc covers the rest.
                        .requestMatchers("/api/v1/checkout/**").permitAll()
                        // Tenant status page (H3, docs/production-launch-roadmap.md): must work with
                        // no session -- a tenant checking it specifically because something might be
                        // wrong must not be blocked by a login. SystemStatusController's own javadoc
                        // covers the reasoning; SystemIncidentAdminController (the write side) is
                        // gated separately, below, by @PreAuthorize, not by this permitAll.
                        .requestMatchers("/status", "/status.html", "/api/v1/status").permitAll()
                        .requestMatchers(
                                "/voice/twilio/inbound",
                                "/voice/twilio/status",
                                "/voice/exotel/inbound",
                                "/voice/exotel/status",
                                "/openai/realtime/incoming",
                                "/media-stream/**",
                                // Platform-level callback URL, not a per-tenant one -- configured
                                // once in the Razorpay Dashboard. Protected by
                                // RazorpayWebhookController's own HMAC signature check, the same
                                // "no tenant principal to authenticate as" reasoning as the
                                // telephony callbacks above, not by Spring Security.
                                "/webhooks/razorpay"
                        ).permitAll()
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/industries/**",
                                "/industries/consumer-services",
                                "/consumer-services.html",
                                "/financial-services.html",
                                "/healthcare.html",
                                "/hotels.html",
                                "/insurance.html",
                                "/retail.html",
                                "/utilities.html",
                                "/restaurants.html",
                                // Was the one industry landing page missing from this list, which made
                                // both /telecom.html and /industries/telecom return 401 to the public
                                // (the latter because IndustrySolutionPageController serves it via
                                // forward:/telecom.html, and the denied forward target propagates).
                                "/telecom.html",
                                "/industry-solution.html",
                                "/voice/demo",
                                "/voice-demo.html",
                                // Standard Checkout integration test page -- see CheckoutController.
                                "/checkout-demo.html",
                                "/assets/**",
                                "/favicon.ico",
                                "/robots.txt",
                                "/sitemap.xml"
                        ).permitAll()
                        // Self-serve signup page: unauthenticated for the same reason
                        // /api/v1/signup itself is -- there is no principal to authenticate as
                        // before the tenant exists.
                        .requestMatchers("/signup", "/signup.html").permitAll()
                        .requestMatchers(SIGN_IN_PATH, "/signin.html", "/api/session").permitAll()
                        // Platform-operator surfaces: genuinely internal, unchanged.
                        .requestMatchers(
                                "/admin/dashboard", "/dashboard.html",
                                "/api/v1/admin/**"
                        )
                        .hasAnyRole("ADMIN", "OPERATOR", "AUDITOR")
                        // Tenant-facing product surfaces. The graph editor moved here from the
                        // operator-only rule above: it was already wired to AgentController's real
                        // tenant-scoped API (which TENANT_ADMIN/AGENT_DESIGNER have held all along,
                        // see the /api/v1/tenants/** rule below), but the *page* admitted only the
                        // four built-in operator accounts -- so the one real agent-authoring UI in
                        // this codebase could never be opened by the customer it was built for.
                        .requestMatchers(
                                "/console", "/console.html",
                                "/knowledge", "/knowledge.html",
                                "/operations", "/operations.html",
                                "/sms-registration", "/sms-registration.html",
                                "/settings", "/settings.html",
                                "/integrations", "/integrations.html",
                                "/models", "/models.html",
                                "/admin/graph-editor", "/graph-editor.html"
                        )
                        .hasAnyRole("PLATFORM_ADMIN", "TENANT_ADMIN", "AGENT_DESIGNER",
                                "ADMIN", "OPERATOR", "AUDITOR")
                        // The model catalog itself: same tenant-facing product-surface roles as the
                        // page above, but not tenant-scoped -- one catalog for every tenant, so this
                        // stays out of the /api/v1/tenants/** rule below.
                        .requestMatchers("/api/v1/models")
                        .hasAnyRole("PLATFORM_ADMIN", "TENANT_ADMIN", "AGENT_DESIGNER",
                                "ADMIN", "OPERATOR", "AUDITOR")
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/api-docs/**")
                        .hasRole("ADMIN")
                        .requestMatchers("/actuator/prometheus", "/actuator/metrics/**")
                        .hasAnyRole("ADMIN", "OPERATOR")
                        .requestMatchers("/api/v1/card-block-requests", "/api/v1/balance-inquiries", "/api/v1/loan-emi-inquiries")
                        .hasAnyRole("ADMIN", "SUPPORT_AGENT", "SERVICE")
                        .requestMatchers("/api/v1/ai/**", "/api/v1/auth/**")
                        .hasAnyRole("ADMIN", "SUPPORT_AGENT", "SERVICE")
                        // Tenant-scoped routes additionally pass through TenantContextInterceptor,
                        // which verifies the principal is entitled to the specific tenant in the path.
                        .requestMatchers("/api/v1/platform/**")
                        .hasAnyRole("PLATFORM_ADMIN", "ADMIN", "OPERATOR", "SERVICE")
                        .requestMatchers("/api/v1/tenants/**")
                        .hasAnyRole("PLATFORM_ADMIN", "TENANT_ADMIN", "AGENT_DESIGNER", "ADMIN", "OPERATOR",
                                "SUPPORT_AGENT", "INTEGRATION_SERVICE", "SERVICE")
                        .anyRequest().authenticated()
                );

        if (oauth2Configured(security.getOauth2())) {
            JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
            jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(new JwtRoleAuthoritiesConverter(security.getJwtRolesClaim()));
            http.oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        }

        return http.build();
    }

    @Bean
    UserDetailsService userDetailsService() {
        AgentProperties.Users users = properties.getSecurity().getUsers();
        // The built-in admin is the platform operator for local and demo use. Tenant-scoped roles
        // (TENANT_ADMIN, AGENT_DESIGNER) are granted through JWT claims in a real deployment; they
        // are declared here so authorization rules can reference them consistently.
        return new InMemoryUserDetailsManager(
                User.withUsername(users.getAdmin().getUsername())
                        .password(users.getAdmin().getPassword())
                        .roles("PLATFORM_ADMIN", "ADMIN", "OPERATOR", "SUPPORT_AGENT", "AUDITOR")
                        .build(),
                User.withUsername(users.getSupport().getUsername())
                        .password(users.getSupport().getPassword())
                        .roles("SUPPORT_AGENT")
                        .build(),
                User.withUsername(users.getOperator().getUsername())
                        .password(users.getOperator().getPassword())
                        .roles("OPERATOR")
                        .build(),
                User.withUsername(users.getAuditor().getUsername())
                        .password(users.getAuditor().getPassword())
                        .roles("AUDITOR")
                        .build()
        );
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(properties.getSecurity().getCorsAllowedOrigins());
        configuration.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Correlation-Id", "X-Service-Api-Key"));
        configuration.setExposedHeaders(List.of("X-Correlation-Id"));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    JwtDecoder jwtDecoder() {
        AgentProperties.Oauth2 oauth2 = properties.getSecurity().getOauth2();
        if (oauth2.getJwkSetUri() != null && !oauth2.getJwkSetUri().isBlank()) {
            return NimbusJwtDecoder.withJwkSetUri(oauth2.getJwkSetUri()).build();
        }
        if (oauth2.getIssuerUri() != null && !oauth2.getIssuerUri().isBlank()) {
            return JwtDecoders.fromIssuerLocation(oauth2.getIssuerUri());
        }
        return token -> {
            throw new IllegalStateException("JWT decoder is not configured. Set OAUTH2_ISSUER_URI or OAUTH2_JWK_SET_URI.");
        };
    }

    private boolean oauth2Configured(AgentProperties.Oauth2 oauth2) {
        return (oauth2.getIssuerUri() != null && !oauth2.getIssuerUri().isBlank())
                || (oauth2.getJwkSetUri() != null && !oauth2.getJwkSetUri().isBlank());
    }
}
