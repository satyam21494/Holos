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
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final AgentProperties properties;
    private final ApiKeyLookup apiKeyLookup;

    public SecurityConfig(AgentProperties properties, ApiKeyLookup apiKeyLookup) {
        this.properties = properties;
        this.apiKeyLookup = apiKeyLookup;
    }

    /**
     * The SSO login flow (redirect to a tenant's IdP, get redirected back) is inherently a
     * browser, session-based interaction -- unlike the rest of this API, which is deliberately
     * {@link SessionCreationPolicy#STATELESS}. Rather than weaken the main chain's session policy,
     * this is a genuinely separate {@link SecurityFilterChain}, matched only to the SSO-specific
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
                        .defaultSuccessUrl("/sso/whoami", true)
                )
                .saml2Login(saml2 -> saml2
                        .relyingPartyRegistrationRepository(samlRelyingPartyRegistrationRepository)
                        .authenticationManager(new ProviderManager(samlAuthenticationProvider))
                        .defaultSuccessUrl("/sso/whoami", true)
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
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .addFilterBefore(
                        new ServiceApiKeyAuthenticationFilter(security, apiKeyLookup),
                        UsernamePasswordAuthenticationFilter.class
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/health", "/actuator/health/**").permitAll()
                        // Self-serve tenant creation: deliberately unauthenticated, the same way any
                        // real signup endpoint is -- there is no principal to authenticate as before
                        // the tenant (and its first API key) exist yet.
                        .requestMatchers("/api/v1/signup").permitAll()
                        .requestMatchers(
                                "/voice/twilio/inbound",
                                "/voice/twilio/status",
                                "/voice/exotel/inbound",
                                "/voice/exotel/status",
                                "/openai/realtime/incoming",
                                "/media-stream/**"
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
                                "/assets/**",
                                "/favicon.ico",
                                "/robots.txt",
                                "/sitemap.xml"
                        ).permitAll()
                        // Self-serve signup page: unauthenticated for the same reason
                        // /api/v1/signup itself is -- there is no principal to authenticate as
                        // before the tenant exists.
                        .requestMatchers("/signup", "/signup.html").permitAll()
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
                                "/admin/graph-editor", "/graph-editor.html"
                        )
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
