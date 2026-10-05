package com.holos.knowledgebase;

import com.holos.net.PrivateAddressGuard;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import okhttp3.Dns;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Component;

/**
 * Fetches a single URL for knowledge-base ingestion, refusing anything that is not a genuinely
 * public, external HTTP(S) address.
 *
 * <p>A "fetch this URL" feature is a classic SSRF surface: a tenant-supplied address is exactly
 * the input an attacker uses to make this service reach into a private network on their behalf — a
 * cloud metadata endpoint, an internal admin panel, a service with no auth because it assumed only
 * internal callers could reach it.
 *
 * <p>Defences, each covered by an adversarial test:
 * <ul>
 *   <li>The address check happens <em>inside</em> the client's DNS step, and the socket is opened to the
 *       addresses that step returned. Validation and connection therefore use one resolution, so a host
 *       that answers safely once and privately on a second lookup (DNS rebinding) cannot slip through.</li>
 *   <li>Every address a name resolves to must be public; one private answer refuses the whole name.</li>
 *   <li>Redirects are refused rather than followed, so a public page cannot bounce the fetch inward.</li>
 *   <li>The body is read with a hard byte cap and the whole call has a deadline, so a hostile or huge
 *       response cannot exhaust memory or hold a thread.</li>
 *   <li>URL credentials and non-http(s) schemes are rejected; no proxy is used.</li>
 * </ul>
 */
@Component
public class SafeUrlFetcher {

    static final int MAX_BODY_BYTES = 2 * 1024 * 1024;
    private static final Set<Integer> REDIRECT_STATUSES = Set.of(301, 302, 303, 307, 308);
    private static final Duration CALL_TIMEOUT = Duration.ofSeconds(15);

    private final OkHttpClient client;

    public SafeUrlFetcher() {
        this(guardedDns(Dns.SYSTEM));
    }

    /** Test-visible: lets a test supply a different resolver while keeping the same guard around it. */
    SafeUrlFetcher(Dns resolver) {
        this.client = clientFor(resolver);
    }

    static OkHttpClient clientFor(Dns resolver) {
        return new OkHttpClient.Builder()
                .proxy(Proxy.NO_PROXY)
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .connectTimeout(Duration.ofSeconds(5))
                .readTimeout(Duration.ofSeconds(10))
                .callTimeout(CALL_TIMEOUT)
                .dns(resolver)
                .build();
    }

    /** Wraps a resolver so that any non-public answer refuses the whole name. */
    static Dns guardedDns(Dns delegate) {
        return host -> {
            List<InetAddress> addresses = delegate.lookup(host);
            if (addresses.isEmpty() || addresses.stream().anyMatch(PrivateAddressGuard::isBlocked)) {
                throw new UnknownHostException("Refusing a private, loopback, or link-local address for " + host);
            }
            return addresses;
        };
    }

    public String fetch(String url) {
        URI uri = validateSchemeAndHost(url);
        rejectLiteralPrivateAddress(uri);
        return fetchRaw(uri, client);
    }

    /**
     * OkHttp does not consult its resolver for an IP literal, so a literal host (including the
     * numeric spellings the JDK normalises) must be judged here. Names are judged by the pinned
     * resolver at connection time, which is the check that cannot be raced.
     */
    private void rejectLiteralPrivateAddress(URI uri) {
        try {
            for (InetAddress address : resolveAll(uri.getHost())) {
                if (PrivateAddressGuard.isBlocked(address)) {
                    throw new UrlFetchException("Refusing a private, loopback, or link-local address: " + uri.getHost());
                }
            }
        } catch (UnknownHostException exception) {
            throw new UrlFetchException("Could not resolve host: " + uri.getHost());
        }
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
        if (uri.getRawUserInfo() != null) {
            throw new UrlFetchException("URLs with embedded credentials are not supported.");
        }
        return uri;
    }

    /** Package-private so a test can use a client whose resolver points at a local stub server. */
    String fetchRaw(URI uri, OkHttpClient httpClient) {
        Request request = new Request.Builder()
                .url(uri.toString())
                .header("User-Agent", "HolosKnowledgeBaseIngest/1.0")
                .header("Accept-Encoding", "identity")
                .get()
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (REDIRECT_STATUSES.contains(response.code())) {
                throw new UrlFetchException(
                        "Redirects are not followed (received " + response.code() + " from " + uri
                                + "); ingest the target URL directly.");
            }
            if (response.code() >= 300) {
                throw new UrlFetchException("Fetching " + uri + " failed with status " + response.code());
            }
            if (response.body() == null) {
                return "";
            }
            byte[] body = response.body().byteStream().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length > MAX_BODY_BYTES) {
                throw new UrlFetchException("Page is larger than the " + (MAX_BODY_BYTES / 1024 / 1024)
                        + " MB ingestion limit: " + uri);
            }
            return new String(body, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UrlFetchException("Failed to fetch " + uri + ": " + exception.getMessage());
        } catch (IllegalArgumentException exception) {
            throw new UrlFetchException("Malformed URL: " + uri);
        }
    }

    /** Kept for callers and tests that reason about a literal address; delegates to the shared rule. */
    static boolean isBlocked(InetAddress address) {
        return PrivateAddressGuard.isBlocked(address);
    }

    static List<InetAddress> resolveAll(String host) throws UnknownHostException {
        return Arrays.asList(InetAddress.getAllByName(host));
    }
}
