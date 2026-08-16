package com.holos.tools.custom;

import com.holos.net.PrivateAddressGuard;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.stereotype.Component;

/**
 * Calls a tenant-declared webhook. Mirrors {@code SafeUrlFetcher}'s SSRF guard exactly — a
 * tenant-supplied endpoint is the identical class of risk as a tenant-supplied ingestion URL, just
 * reached by a different feature — and shares its address predicate via
 * {@link PrivateAddressGuard} rather than re-declaring it.
 *
 * <p>Redirects are refused outright, the same deliberate narrowing {@code SafeUrlFetcher} makes,
 * for the same reason: a tool endpoint a tenant configured should not need one, and following a
 * redirect chain re-opens the exact address validation this class exists to close.
 * DNS-rebinding — a host resolving safely at validation time and to a private address by the time
 * the connection opens — is not defended against, the same stated gap as the URL fetcher.
 */
@Component
public class WebhookToolInvoker {

    private final HttpClient httpClient;

    public WebhookToolInvoker() {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
    }

    /** Test-visible: lets a test point this at a client with different timeouts, not at a different guard. */
    WebhookToolInvoker(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public WebhookToolResult invoke(String url, String jsonBody, Duration timeout) {
        URI uri = validateSchemeAndHost(url);
        validateNotPrivateAddress(uri);
        return invokeRaw(uri, jsonBody, timeout, httpClient);
    }

    private URI validateSchemeAndHost(String url) {
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException exception) {
            throw new WebhookInvocationException("Malformed webhook URL: " + url);
        }
        String scheme = uri.getScheme();
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
            throw new WebhookInvocationException("Only http/https webhook URLs are supported: " + url);
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new WebhookInvocationException("Webhook URL has no host: " + url);
        }
        return uri;
    }

    private void validateNotPrivateAddress(URI uri) {
        InetAddress address;
        try {
            address = InetAddress.getByName(uri.getHost());
        } catch (UnknownHostException exception) {
            throw new WebhookInvocationException("Could not resolve webhook host: " + uri.getHost());
        }
        if (PrivateAddressGuard.isBlocked(address)) {
            throw new WebhookInvocationException(
                    "Refusing to call a private, loopback, or link-local address: " + uri.getHost());
        }
    }

    /**
     * Package-private so a test can exercise the actual HTTP mechanics — status handling, redirect
     * refusal, response body extraction — against a local stub server, which is necessarily bound to
     * a loopback address {@link #validateNotPrivateAddress} would otherwise, correctly, refuse.
     */
    WebhookToolResult invokeRaw(URI uri, String jsonBody, Duration timeout, HttpClient client) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("User-Agent", "HolosCustomTool/1.0")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException exception) {
            throw new WebhookInvocationException("Failed to call " + uri + ": " + exception.getMessage());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new WebhookInvocationException("Interrupted while calling " + uri);
        }

        if (response.statusCode() >= 300 && response.statusCode() < 400) {
            throw new WebhookInvocationException(
                    "Redirects are not followed (received " + response.statusCode() + " from " + uri + ").");
        }
        return new WebhookToolResult(response.statusCode(), response.body());
    }
}
