package com.holos.integrationsconsole;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import org.springframework.stereotype.Service;
import static com.holos.integrationsconsole.IntegrationDtos.*;

@Service
public class IntegrationDiagnostics {
    private final IntegrationConnections connections;
    private final IntegrationStore store;
    private final IntegrationHttpClient http;
    private final IntegrationUrlPolicy urls;
    public IntegrationDiagnostics(IntegrationConnections connections, IntegrationStore store, IntegrationHttpClient http, IntegrationUrlPolicy urls) {
        this.connections = connections; this.store = store; this.http = http; this.urls = urls;
    }

    public Diagnostic test(String tenant, String key, String actor) {
        var c = connections.require(tenant, key);
        long start = System.nanoTime();
        return store.transactions.execute(tx -> {
            connections.lock(tenant, c);
            var state = store.state(tenant, key);
            Instant previous = IntegrationStore.instant(state.get("last_successful_at"));
            Instant expiry = IntegrationStore.instant(state.get("expires_at"));
            String status; String message; Integer code = null;
            if (!c.enabled()) { status = "DISABLED"; message = "Connection is disabled; no request was sent."; }
            else if (!connections.mode(c.category()).equals("LIVE")) { status = "MOCK_MODE"; message = "Provider routing is in mock mode; no external request was sent."; }
            else if (expiry != null && !expiry.isAfter(Instant.now())) { status = "EXPIRED"; message = "Credential has expired; reconnect or refresh OAuth."; }
            else if (java.util.Set.of("POSTGRESQL", "MONGODB", "LEADSQUARED").contains(c.provider())) {
                status = "UNSUPPORTED"; message = "A safe read-only diagnostic is not implemented for this provider; no request was sent.";
            } else {
                try {
                    String base = urls.baseUrl(c.provider(), c.domain());
                    String path = switch (c.provider()) {
                        case "HUBSPOT" -> "/crm/v3/objects/contacts?limit=1&properties=phone";
                        case "SALESFORCE" -> "/services/data/v59.0/limits";
                        case "ZOHO" -> "/crm/v6/Leads?per_page=1";
                        case "ZENDESK" -> "/api/v2/users/me.json";
                        case "FRESHDESK" -> "/api/v2/tickets?per_page=1";
                        case "GOOGLE_CALENDAR" -> "/calendar/v3/users/me/calendarList?maxResults=1";
                        case "GOOGLE_SHEETS" -> "/v4/spreadsheets/" + resource(c.secondary()) + "?fields=spreadsheetId";
                        case "CALENDLY" -> "/users/me";
                        case "CAL_COM" -> "/me";
                        case "NOTION" -> "/v1/users/me";
                        case "AIRTABLE" -> "/v0/meta/whoami";
                        case "BIGQUERY" -> "/bigquery/v2/projects/" + resource(c.secondary()) + "/datasets?maxResults=1";
                        default -> throw new IllegalArgumentException("Unsupported diagnostic provider");
                    };
                    String authorization = c.provider().equals("ZOHO") ? "Zoho-oauthtoken " + c.token()
                            : c.provider().equals("FRESHDESK") ? "Basic " + Base64.getEncoder().encodeToString((c.token() + ":X").getBytes(StandardCharsets.UTF_8))
                            : "Bearer " + c.token();
                    Map<String, String> headers = c.provider().equals("NOTION")
                            ? Map.of("Authorization", authorization, "Notion-Version", "2022-06-28") : Map.of("Authorization", authorization);
                    code = http.read(base + path, headers);
                    status = code >= 200 && code < 300 ? "HEALTHY" : code == 401 ? "AUTH_FAILED" : code == 403 ? "PERMISSION_DENIED" : code == 429 ? "RATE_LIMITED" : "PROVIDER_ERROR";
                    message = status.equals("HEALTHY") ? "Read-only provider request succeeded. Write permissions were not tested."
                            : "Read-only provider request returned HTTP " + code + ". Provider response bodies are not retained.";
                } catch (RuntimeException exception) {
                    status = "FAILED"; message = "Diagnostic could not run: check provider domain, credentials, and network access.";
                }
            }
            Instant now = Instant.now();
            Diagnostic diagnostic = new Diagnostic(status, true, now, message, code, (System.nanoTime() - start) / 1_000_000,
                    status.equals("HEALTHY") ? now : previous);
            store.diagnostic(tenant, key, diagnostic);
            store.audit(tenant, key, "DIAGNOSTIC", status, actor, message);
            return diagnostic;
        });
    }

    private String resource(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Resource identifier required");
        return IntegrationHttpClient.encode(value);
    }
}
