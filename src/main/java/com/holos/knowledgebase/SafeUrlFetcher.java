package com.holos.knowledgebase;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Fetches a single URL for knowledge-base ingestion, refusing anything that is not a genuinely
 * public, external HTTP(S) address.
 *
 * <p>A "fetch this URL" feature is a classic SSRF surface: a tenant-supplied address is exactly
 * the input an attacker uses to make this service reach into a private network on their behalf — a
 * cloud metadata endpoint, an internal admin panel, a service with no auth because it assumed only
 * internal callers could reach it. This class exists specifically to close that off before URL
 * ingestion has any caller at all, the same "gate built before the risky feature ships" discipline
 * already applied elsewhere in this codebase.
 *
 * <p>Two deliberate narrowings, not full production-grade SSRF hardening: redirects are refused
 * outright rather than followed and re-validated hop by hop (simpler, and a real content source
 * should not need one for ingestion), and DNS-rebinding — where a hostname resolves safely at
 * validation time and to a private address by the time the connection actually opens — is not
 * defended against. Both are real, known gaps worth closing before this fetches URLs a tenant does
 * not control, not before then.
 */
@Component
public class SafeUrlFetcher {

    private static final Set<Integer> REDIRECT_STATUSES = Set.of(301, 302, 303, 307, 308);

    private final HttpClient httpClient;

    public SafeUrlFetcher() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
    }

    /** Test-visible: lets a test point this at a client with different timeouts, not at a different guard. */
    SafeUrlFetcher(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public String fetch(String url) {
        URI uri = validateSchemeAndHost(url);
        validateNotPrivateAddress(uri);
        return fetchRaw(uri, httpClient);
    }

    private URI validateSchemeAndHost(String url) {
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException exception) {
            throw new UrlFetchException("Malformed URL: " + url);
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new UrlFetchException("Only http/https URLs are supported: " + url);
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new UrlFetchException("URL has no host: " + url);
        }
        return uri;
    }

    private void validateNotPrivateAddress(URI uri) {
        InetAddress address;
        try {
            address = InetAddress.getByName(uri.getHost());
        } catch (UnknownHostException exception) {
            throw new UrlFetchException("Could not resolve host: " + uri.getHost());
        }
        if (isBlocked(address)) {
            throw new UrlFetchException(
                    "Refusing to fetch a private, loopback, or link-local address: " + uri.getHost());
        }
    }

    /**
     * Package-private and static specifically so this is directly unit-testable against constructed
     * addresses, without needing DNS or a network call to exercise every case.
     */
    static boolean isBlocked(InetAddress address) {
        return address.isLoopbackAddress()
                || address.isSiteLocalAddress()
                || address.isLinkLocalAddress()
                || address.isMulticastAddress()
                || address.isAnyLocalAddress();
    }

    /**
     * Package-private so a test can exercise the actual HTTP mechanics — status handling, redirect
     * refusal, response body extraction — against a local stub server, which is necessarily bound to
     * a loopback address {@link #isBlocked} would otherwise, correctly, refuse.
     */
    String fetchRaw(URI uri, HttpClient client) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "HolosKnowledgeBaseIngest/1.0")
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException exception) {
            throw new UrlFetchException("Failed to fetch " + uri + ": " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new UrlFetchException("Interrupted while fetching " + uri);
        }

        if (REDIRECT_STATUSES.contains(response.statusCode())) {
            throw new UrlFetchException(
                    "Redirects are not followed (received " + response.statusCode() + " from " + uri
                            + "); ingest the target URL directly.");
        }
        if (response.statusCode() >= 300) {
            throw new UrlFetchException("Fetching " + uri + " failed with status " + response.statusCode());
        }
        return response.body();
    }
}
