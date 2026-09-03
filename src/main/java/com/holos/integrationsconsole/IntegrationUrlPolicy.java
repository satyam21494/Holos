package com.holos.integrationsconsole;

import com.holos.net.PrivateAddressGuard;
import java.net.InetAddress;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class IntegrationUrlPolicy {
    public String baseUrl(String provider, String configured) {
        String fallback = switch (provider) {
            case "HUBSPOT" -> "https://api.hubapi.com";
            case "GOOGLE_CALENDAR" -> "https://www.googleapis.com";
            case "GOOGLE_SHEETS" -> "https://sheets.googleapis.com";
            case "CALENDLY" -> "https://api.calendly.com";
            case "CAL_COM" -> "https://api.cal.com/v2";
            case "NOTION" -> "https://api.notion.com";
            case "AIRTABLE" -> "https://api.airtable.com";
            case "BIGQUERY" -> "https://bigquery.googleapis.com";
            default -> null;
        };
        String value = configured == null || configured.isBlank() ? fallback : configured;
        if (value == null) throw new IllegalArgumentException("A provider API domain is required");
        if ("POSTGRESQL".equals(provider)) {
            if (!value.startsWith("jdbc:postgresql://")) throw new IllegalArgumentException("Expected a PostgreSQL JDBC URL");
            URI db = URI.create(value.substring(5));
            if (db.getHost() == null || db.getUserInfo() != null || db.getFragment() != null)
                throw new IllegalArgumentException("Invalid PostgreSQL JDBC URL");
            return value;
        }
        URI uri = URI.create(value);
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (!"https".equals(uri.getScheme()) || uri.getUserInfo() != null || uri.getQuery() != null
                || uri.getFragment() != null || (uri.getPort() != -1 && uri.getPort() != 443))
            throw new IllegalArgumentException("Provider API domain must be an HTTPS URL without credentials, query, or fragment");
        boolean allowed = switch (provider) {
            case "HUBSPOT" -> host.equals("api.hubapi.com");
            case "SALESFORCE" -> host.endsWith(".my.salesforce.com") || host.endsWith(".salesforce.com");
            case "ZOHO" -> Set.of("www.zohoapis.com", "www.zohoapis.in", "www.zohoapis.eu", "www.zohoapis.com.au",
                    "www.zohoapis.jp", "www.zohoapis.ca", "www.zohoapis.com.cn", "www.zohoapis.sa").contains(host);
            case "LEADSQUARED" -> host.endsWith(".leadsquared.com");
            case "ZENDESK" -> host.endsWith(".zendesk.com");
            case "FRESHDESK" -> host.endsWith(".freshdesk.com");
            case "GOOGLE_CALENDAR" -> host.equals("www.googleapis.com");
            case "GOOGLE_SHEETS" -> host.equals("sheets.googleapis.com");
            case "CALENDLY" -> host.equals("api.calendly.com");
            case "CAL_COM" -> host.equals("api.cal.com");
            case "NOTION" -> host.equals("api.notion.com");
            case "AIRTABLE" -> host.equals("api.airtable.com");
            case "BIGQUERY" -> host.equals("bigquery.googleapis.com");
            case "MONGODB" -> host.equals("data.mongodb-api.com");
            default -> false;
        };
        if (!allowed) throw new IllegalArgumentException("API host is not allowlisted for this provider");
        String path = uri.getPath();
        if (path != null && !path.isEmpty() && !path.equals("/")
                && !(provider.equals("CAL_COM") && Set.of("/v2", "/v2/").contains(path))
                && !(provider.equals("MONGODB") && path.startsWith("/app/")))
            throw new IllegalArgumentException("API domain must not include an arbitrary path");
        return value.replaceAll("/+$", "");
    }

    public void validatePublic(String url) {
        try {
            for (InetAddress address : InetAddress.getAllByName(URI.create(url).getHost())) {
                byte[] bytes = address.getAddress();
                boolean uniqueLocal = bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;
                if (PrivateAddressGuard.isBlocked(address) || uniqueLocal)
                    throw new IllegalArgumentException("Provider host resolves to a private or reserved address");
            }
        } catch (java.net.UnknownHostException exception) {
            throw new IllegalArgumentException("Provider host cannot be resolved");
        }
    }
}
