package com.holos.integrationsconsole;

import com.holos.provider.calendar.CalendarProvider;
import com.holos.provider.crm.CrmProvider;
import com.holos.provider.datasource.DataSourceProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import static com.holos.integrationsconsole.IntegrationDtos.*;

@Service
public class IntegrationCatalog {
    private final IntegrationConnections connections;
    private final Environment environment;
    public IntegrationCatalog(IntegrationConnections connections, Environment environment) {
        this.connections = connections; this.environment = environment;
    }

    public List<CatalogEntry> list(String query, String category) {
        List<CatalogEntry> entries = new ArrayList<>();
        for (var p : CrmProvider.values()) entries.add(entry(p.name(), "CRM"));
        for (var p : CalendarProvider.values()) entries.add(entry(p.name(), "CALENDAR"));
        for (var p : DataSourceProvider.values()) entries.add(entry(p.name(), "DATASOURCE"));
        boolean mcp = org.springframework.util.ClassUtils.isPresent("com.holos.provider.mcp.McpController", getClass().getClassLoader());
        entries.add(new CatalogEntry("MCP", "Model Context Protocol", "MCP", mcp, mcp ? "ON_DEMAND" : "UNAVAILABLE",
                false, false, List.of(), mcp ? List.of("tool_discovery", "confirmed_tool_playground") : List.of(),
                List.of("Agent graph import and runtime MCP binding are not supported.",
                        mcp ? "Managed through the separate MCP connection API." : "No MCP client is installed in this build."), List.of(), List.of()));
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        return entries.stream().filter(e -> category == null || category.isBlank() || e.category().equalsIgnoreCase(category))
                .filter(e -> (e.id() + " " + e.name() + " " + e.category()).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private CatalogEntry entry(String id, String category) {
        List<String> limits = new ArrayList<>();
        limits.add("Stored credentials alone do not prove provider connectivity; run a read-only diagnostic.");
        if (category.equals("CRM")) limits.add("Explicit outbound interaction jobs only. No inbound, bidirectional, automatic call-end sync, or arbitrary provider-field mapping.");
        else limits.add("CRM field mappings and sync jobs are not supported for this adapter.");
        if (id.equals("LEADSQUARED")) limits.add("Interaction logging requires a tenant-specific numeric activityConfig.");
        if (id.equals("CALENDLY") || id.equals("CAL_COM")) limits.add("Existing booking adapters need provider-contract validation; this console offers setup and read-only diagnostics, not booking verification.");
        if (id.equals("MONGODB")) limits.add("The existing adapter targets the retired Atlas Data API; new live use is unavailable.");
        if (id.equals("POSTGRESQL")) limits.add("Automatic network diagnostics are unsupported; configure a database read-only user and network egress controls.");
        boolean oauth = List.of("SALESFORCE", "GOOGLE_CALENDAR", "GOOGLE_SHEETS").contains(id);
        String prefix = "agent.integrations.oauth." + (id.equals("SALESFORCE") ? "salesforce" : "google");
        boolean configured = oauth && !environment.getProperty(prefix + ".client-id", "").isBlank()
                && !environment.getProperty(prefix + ".client-secret", "").isBlank()
                && !environment.getProperty("agent.integrations.oauth.redirect-uris", "").isBlank();
        if (!oauth) limits.add("Interactive OAuth is not implemented for this provider; use its existing manual credential API.");
        return new CatalogEntry(id, displayName(id), category, true,
                id.equals("MONGODB") ? "UNAVAILABLE" : connections.mode(category), oauth, configured,
                category.equals("CRM") ? List.of("OUTBOUND") : List.of("READ"),
                category.equals("CRM") ? List.of("interaction_sync", "field_mapping", "read_only_diagnostics")
                        : id.equals("POSTGRESQL") || id.equals("MONGODB") ? List.of("manual_configuration")
                        : List.of("manual_configuration", "read_only_diagnostics"), limits, fields(id, category),
                oauth ? List.of(IntegrationOAuthService.scopes(id).split(" ")) : List.of());
    }

    private List<ConfigField> fields(String id, String category) {
        List<ConfigField> fields = new ArrayList<>();
        if (category.equals("DATASOURCE")) fields.add(new ConfigField("name", "Connection name", true, false, "1-80 letters, digits, dot, underscore or hyphen."));
        fields.add(new ConfigField("accessToken", id.equals("POSTGRESQL") ? "Password" : id.equals("FRESHDESK") ? "Freshdesk API key"
                : id.equals("ZENDESK") ? "Zendesk OAuth bearer token" : "Access token / API key", true, true,
                id.equals("FRESHDESK") ? "Your Freshdesk API key; the server applies Basic authentication with this key and password X."
                : id.equals("ZENDESK") ? "OAuth access token, not an email/API-token pair. Stored encrypted and sent as Bearer authentication."
                : "Encrypted at rest; never returned in full."));
        String secondary = switch (id) {
            case "LEADSQUARED" -> "Secret key";
            case "GOOGLE_CALENDAR" -> "Calendar ID (defaults to primary)";
            case "CALENDLY" -> "Event type URI";
            case "CAL_COM" -> "Event type slug";
            case "GOOGLE_SHEETS" -> "Spreadsheet ID";
            case "POSTGRESQL" -> "Database username";
            case "BIGQUERY" -> "Project ID";
            default -> null;
        };
        if (secondary != null) fields.add(new ConfigField("secondaryCredential", secondary, !id.equals("GOOGLE_CALENDAR") && !id.equals("GOOGLE_SHEETS"),
                id.equals("LEADSQUARED"), secondary));
        fields.add(new ConfigField("apiDomain", "API domain", List.of("ZOHO", "LEADSQUARED", "SALESFORCE", "ZENDESK", "FRESHDESK", "POSTGRESQL").contains(id), false,
                id.equals("POSTGRESQL") ? "jdbc:postgresql://host/database" : "Provider HTTPS origin only; standard fixed domains can be left empty."));
        if (id.equals("LEADSQUARED")) fields.add(new ConfigField("activityConfig", "Activity event code", false, false, "Numeric custom activity event code; omitted means contact-only sync."));
        if (category.equals("DATASOURCE")) fields.add(new ConfigField("configurationJson", "Configuration JSON", false, false, "Adapter-specific settings. Do not place secrets here."));
        return fields;
    }

    private String displayName(String id) {
        return switch (id) {
            case "HUBSPOT" -> "HubSpot"; case "SALESFORCE" -> "Salesforce"; case "ZOHO" -> "Zoho CRM";
            case "LEADSQUARED" -> "LeadSquared"; case "ZENDESK" -> "Zendesk"; case "FRESHDESK" -> "Freshdesk";
            case "GOOGLE_CALENDAR" -> "Google Calendar"; case "CALENDLY" -> "Calendly"; case "CAL_COM" -> "Cal.com";
            case "GOOGLE_SHEETS" -> "Google Sheets"; case "POSTGRESQL" -> "PostgreSQL"; case "BIGQUERY" -> "BigQuery";
            case "MONGODB" -> "MongoDB Atlas (legacy Data API)"; case "AIRTABLE" -> "Airtable"; default -> "Notion";
        };
    }
}
