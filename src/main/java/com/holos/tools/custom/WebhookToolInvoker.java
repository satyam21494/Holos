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
    private final okhttp3.OkHttpClient pinnedClient = new okhttp3.OkHttpClient.Builder()
            .proxy(java.net.Proxy.NO_PROXY)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(Duration.ofSeconds(5))
            .dns(host -> {
                var addresses = java.util.Arrays.asList(InetAddress.getAllByName(host));
                if (addresses.stream().anyMatch(PrivateAddressGuard::isBlocked)) {
                    throw new UnknownHostException("Private webhook destination rejected.");
                }
                return addresses;
            }).build();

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
        return invokePinned(uri, jsonBody, timeout, java.util.Map.of());
    }

    public WebhookToolResult invoke(String url, String jsonBody, Duration timeout, java.util.Map<String, String> headers) {
        URI uri = validateSchemeAndHost(url);
        validateNotPrivateAddress(uri);
        if (!headers.isEmpty() && !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new WebhookInvocationException("Authenticated webhooks require HTTPS.");
        }
        return invokePinned(uri, jsonBody, timeout, headers);
    }

    private WebhookToolResult invokePinned(URI uri, String jsonBody, Duration timeout, java.util.Map<String, String> headers) {
        if (jsonBody.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 65536) {
            throw new WebhookInvocationException("Webhook request exceeds allowed size.");
        }
        var request = new okhttp3.Request.Builder().url(uri.toString())
                .header("User-Agent", "HolosCustomTool/1.0")
                .post(okhttp3.RequestBody.create(jsonBody, okhttp3.MediaType.get("application/json; charset=utf-8")));
        headers.forEach(request::header);
        // OkHttp opens the socket to the addresses returned by the guarded DNS resolver itself.
        var client = pinnedClient.newBuilder().callTimeout(timeout).readTimeout(timeout).writeTimeout(timeout).build();
        try (var response = client.newCall(request.build()).execute()) {
            if (response.code() >= 300 && response.code() < 400) {
                throw new WebhookInvocationException("Redirects are not followed.");
            }
            byte[] body = response.body() == null ? new byte[0] : response.body().byteStream().readNBytes(65537);
            if (body.length > 65536) throw new WebhookInvocationException("Webhook response exceeds allowed size.");
            return new WebhookToolResult(response.code(), new String(body, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException exception) {
            throw new WebhookInvocationException("Webhook request failed or destination was rejected.");
        }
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
        if (uri.getUserInfo() != null) throw new WebhookInvocationException("URL credentials are not supported.");
        return uri;
    }

    private void validateNotPrivateAddress(URI uri) {
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(uri.getHost());
        } catch (UnknownHostException exception) {
            throw new WebhookInvocationException("Could not resolve webhook host: " + uri.getHost());
        }
        if (java.util.Arrays.stream(addresses).anyMatch(PrivateAddressGuard::isBlocked)) {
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
        return invokeRaw(uri, jsonBody, timeout, client, java.util.Map.of());
    }

    WebhookToolResult invokeRaw(URI uri, String jsonBody, Duration timeout, HttpClient client, java.util.Map<String, String> headers) {
        if (jsonBody.length() > 65536) throw new WebhookInvocationException("Webhook request exceeds allowed size.");
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("User-Agent", "HolosCustomTool/1.0")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        headers.forEach(builder::header);
        HttpRequest request = builder.build();

        HttpResponse<String> response;
        try {
            response = client.send(request, info -> new BoundedWebhookBodySubscriber());
        } catch (IOException exception) {
            throw new WebhookInvocationException("Webhook request failed or response exceeded allowed size.");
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
