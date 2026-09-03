package com.holos.integrationsconsole;

import com.holos.provider.calendar.CalendarConnectionService;
import com.holos.provider.calendar.CalendarProvider;
import com.holos.provider.crm.CrmConnectionService;
import com.holos.provider.crm.CrmProvider;
import com.holos.provider.datasource.ConnectDataSourceRequest;
import com.holos.provider.datasource.DataSourceConnectionService;
import com.holos.provider.datasource.DataSourceProvider;
import com.holos.provider.telephony.EncryptedCredentialConverter;
import com.holos.security.AuthenticatedActor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static com.holos.integrationsconsole.IntegrationDtos.*;

@Service
public class IntegrationOAuthService {
    private static final String SESSION_ATTRIBUTE = IntegrationOAuthService.class.getName() + ".pending";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Environment environment;
    private final IntegrationHttpClient http;
    private final IntegrationStore store;
    private final IntegrationConnections connections;
    private final IntegrationSafety safety;
    private final CrmConnectionService crm;
    private final CalendarConnectionService calendar;
    private final DataSourceConnectionService data;
    private final IntegrationUrlPolicy urls;

    public IntegrationOAuthService(Environment environment, IntegrationHttpClient http, IntegrationStore store,
                                   IntegrationConnections connections, IntegrationSafety safety, CrmConnectionService crm,
                                   CalendarConnectionService calendar, DataSourceConnectionService data, IntegrationUrlPolicy urls) {
        this.environment = environment; this.http = http; this.store = store; this.connections = connections;
        this.safety = safety; this.crm = crm; this.calendar = calendar; this.data = data; this.urls = urls;
    }

    record Pending(String tenant, String provider, String actor, String sessionId, String state, String verifier,
                   String redirectUri, String name, String resource, Instant expiresAt) implements Serializable { }

    public OAuthStart start(String tenant, String provider, OAuthStartRequest input,
                            HttpServletRequest request, Authentication authentication) {
        String actor = authenticated(authentication);
        requireProvider(provider);
        IntegrationSyncService.confirm(input.confirmed());
        credentials(provider);
        allowRedirect(input.redirectUri());
        EncryptedCredentialConverter.ensureConfigured();
        String key = key(provider, input.name());
        if (provider.equals("GOOGLE_SHEETS") && (input.resource() == null || !input.resource().matches("[A-Za-z0-9_-]{1,200}")))
            throw new IllegalArgumentException("Google Sheets OAuth requires resource=spreadsheetId");
        safety.assertCanChange(tenant, key);
        HttpSession session = request.getSession(true);
        String verifier = random();
        Instant expiry = Instant.now().plusSeconds(600);
        Pending pending = new Pending(tenant, provider, actor, session.getId(), random(), verifier, input.redirectUri(),
                input.name(), input.resource(), expiry);
        synchronized (session) { session.setAttribute(SESSION_ATTRIBUTE, pending); }
        Map<String, String> params = new LinkedHashMap<>();
        params.put("client_id", credentials(provider).get("client_id"));
        params.put("redirect_uri", input.redirectUri());
        params.put("response_type", "code");
        params.put("scope", scopes(provider));
        params.put("state", pending.state());
        params.put("code_challenge", challenge(verifier));
        params.put("code_challenge_method", "S256");
        if (!provider.equals("SALESFORCE")) { params.put("access_type", "offline"); params.put("prompt", "consent"); }
        String endpoint = provider.equals("SALESFORCE") ? "https://login.salesforce.com/services/oauth2/authorize" : "https://accounts.google.com/o/oauth2/v2/auth";
        String query = params.entrySet().stream().map(e -> IntegrationHttpClient.encode(e.getKey()) + "=" + IntegrationHttpClient.encode(e.getValue()))
                .collect(java.util.stream.Collectors.joining("&"));
        store.audit(tenant, key, "OAUTH_STARTED", "PENDING", actor, "Session-bound OAuth authorization started; no credentials saved yet.");
        return new OAuthStart(endpoint + "?" + query, expiry, java.util.List.of(scopes(provider).split(" ")));
    }

    public Connection callback(String tenant, String provider, OAuthCallback input,
                               HttpServletRequest request, Authentication authentication) {
        String actor = authenticated(authentication);
        requireProvider(provider);
        allowRedirect(input.redirectUri());
        HttpSession session = request.getSession(false);
        if (session == null) throw invalidState();
        Pending pending;
        synchronized (session) {
            Object value = session.getAttribute(SESSION_ATTRIBUTE);
            if (!(value instanceof Pending stored)) throw invalidState();
            if (!stored.tenant().equals(tenant) || !stored.provider().equals(provider) || !stored.actor().equals(actor)
                    || !stored.sessionId().equals(session.getId()) || !stored.redirectUri().equals(input.redirectUri())
                    || input.state() == null || !MessageDigest.isEqual(stored.state().getBytes(StandardCharsets.UTF_8), input.state().getBytes(StandardCharsets.UTF_8))
                    || !stored.expiresAt().isAfter(Instant.now())) throw invalidState();
            session.removeAttribute(SESSION_ATTRIBUTE);
            pending = stored;
        }
        if (input.code() == null || input.code().isBlank() || input.code().length() > 4000) throw new IllegalArgumentException("Authorization code is required");
        String key = key(provider, pending.name());
        safety.assertCanChange(tenant, key);
        Map<String, String> form = credentials(provider);
        form.put("grant_type", "authorization_code"); form.put("code", input.code());
        form.put("redirect_uri", pending.redirectUri()); form.put("code_verifier", pending.verifier());
        try {
            var token = http.exchange(provider.equals("SALESFORCE") ? "https://login.salesforce.com/services/oauth2/token" : "https://oauth2.googleapis.com/token", form);
            String access = token.path("access_token").asText();
            String refresh = token.path("refresh_token").asText(null);
            long ttl = token.path("expires_in").asLong(0);
            Instant expiry = ttl > 0 && ttl <= 31536000 ? Instant.now().plusSeconds(ttl) : null;
            String domain = provider.equals("SALESFORCE") ? urls.baseUrl(provider, token.path("instance_url").asText(null)) : null;
            return store.transactions.execute(tx -> {
                if (provider.equals("SALESFORCE")) crm.connect(tenant, CrmProvider.SALESFORCE, access, null, domain, null, authentication, null);
                else if (provider.equals("GOOGLE_CALENDAR")) calendar.connect(tenant, CalendarProvider.GOOGLE_CALENDAR, access,
                        pending.resource() == null || pending.resource().isBlank() ? "primary" : pending.resource(), null, authentication, null);
                else data.connect(tenant, pending.name(), new ConnectDataSourceRequest(DataSourceProvider.GOOGLE_SHEETS,
                            access, pending.resource(), null, null, true, null), authentication);
                var c = connections.require(tenant, key);
                connections.lock(tenant, c);
                store.oauth(tenant, key, refresh, expiry);
                store.audit(tenant, key, "OAUTH_COMPLETED", "CONFIGURED", actor, "OAuth credentials encrypted and saved. Connectivity remains unverified.");
                return connections.response(tenant, c);
            });
        } catch (RuntimeException exception) {
            store.audit(tenant, key, "OAUTH_FAILED", "FAILED", actor, "OAuth connection failed; restart authorization. No provider response or code was retained.");
            throw exception;
        }
    }

    private Map<String, String> credentials(String provider) {
        String prefix = "agent.integrations.oauth." + (provider.equals("SALESFORCE") ? "salesforce" : "google");
        String id = environment.getProperty(prefix + ".client-id", "");
        String secret = environment.getProperty(prefix + ".client-secret", "");
        if (id.isBlank() || secret.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OAuth application is not configured on this server");
        return new LinkedHashMap<>(Map.of("client_id", id, "client_secret", secret));
    }

    private void allowRedirect(String redirect) {
        Set<String> allowed = Arrays.stream(environment.getProperty("agent.integrations.oauth.redirect-uris", "").split(","))
                .map(String::trim).filter(s -> !s.isBlank()).collect(java.util.stream.Collectors.toSet());
        if (redirect == null || !allowed.contains(redirect)) throw new IllegalArgumentException("OAuth redirectUri is not on the server allowlist");
        URI uri = URI.create(redirect);
        boolean localhost = Set.of("localhost", "127.0.0.1", "[::1]").contains(String.valueOf(uri.getHost()));
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getFragment() != null
                || (!"https".equals(uri.getScheme()) && !(localhost && "http".equals(uri.getScheme()))))
            throw new IllegalArgumentException("OAuth redirect must use HTTPS (HTTP is allowed only for explicitly allowlisted localhost development)");
    }

    private String key(String provider, String name) {
        if (provider.equals("SALESFORCE")) return "crm";
        if (provider.equals("GOOGLE_CALENDAR")) return "calendar";
        if (name == null || !name.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,79}")) throw new IllegalArgumentException("Google Sheets OAuth requires a valid connection name");
        return "datasource:" + name;
    }
    static String scopes(String provider) {
        return switch (provider) {
            case "SALESFORCE" -> "api refresh_token";
            case "GOOGLE_CALENDAR" -> "https://www.googleapis.com/auth/calendar.events https://www.googleapis.com/auth/calendar.freebusy https://www.googleapis.com/auth/calendar.calendarlist.readonly";
            default -> "https://www.googleapis.com/auth/spreadsheets.readonly";
        };
    }
    private void requireProvider(String provider) {
        if (!Set.of("SALESFORCE", "GOOGLE_CALENDAR", "GOOGLE_SHEETS").contains(provider))
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Interactive OAuth is not implemented for this provider");
    }
    private String authenticated(Authentication authentication) {
        String actor = AuthenticatedActor.resolve(authentication, null);
        if (actor == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "OAuth requires an authenticated browser session");
        return actor;
    }
    private ResponseStatusException invalidState() { return new ResponseStatusException(HttpStatus.BAD_REQUEST, "OAuth state is invalid, expired, already used, or belongs to another session"); }
    private String random() { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    static String challenge(String verifier) {
        try { return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII))); }
        catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
}
