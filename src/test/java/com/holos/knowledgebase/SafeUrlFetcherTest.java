package com.holos.knowledgebase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code isBlocked} is tested directly against constructed addresses — no DNS or network needed to
 * exercise every case. The actual HTTP mechanics (status handling, redirect refusal, body
 * extraction) are tested against a real local stub server via the package-private {@code fetchRaw},
 * which deliberately bypasses the address guard — a local stub necessarily binds to a loopback
 * address the guard would, correctly, refuse. One further test proves the guard is actually wired
 * into the public {@code fetch} path end to end, not just correct in isolation.
 */
class SafeUrlFetcherTest {

    private HttpServer server;
    private SafeUrlFetcher fetcher;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        fetcher = new SafeUrlFetcher(HttpClient.newHttpClient());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void loopbackAddressesAreBlocked() throws UnknownHostException {
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("127.0.0.1"))).isTrue();
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("::1"))).isTrue();
    }

    @Test
    void privateAndLinkLocalAddressesAreBlocked() throws UnknownHostException {
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("10.0.0.5"))).isTrue();
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("192.168.1.1"))).isTrue();
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("172.16.0.1"))).isTrue();
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("169.254.169.254"))).isTrue(); // cloud metadata
    }

    @Test
    void ordinaryPublicAddressesAreNotBlocked() throws UnknownHostException {
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("8.8.8.8"))).isFalse();
        assertThat(SafeUrlFetcher.isBlocked(InetAddress.getByName("93.184.216.34"))).isFalse();
    }

    @Test
    void nonHttpSchemesAreRejected() {
        assertThatThrownBy(() -> fetcher.fetch("ftp://example.com/file"))
                .isInstanceOf(UrlFetchException.class)
                .hasMessageContaining("http/https");
    }

    @Test
    void malformedUrlsAreRejected() {
        assertThatThrownBy(() -> fetcher.fetch("not a url at all"))
                .isInstanceOf(UrlFetchException.class);
    }

    @Test
    void theRealPublicFetchPathRefusesALoopbackAddress() {
        stub("/", 200, "hello");

        assertThatThrownBy(() -> fetcher.fetch("http://127.0.0.1:" + server.getAddress().getPort() + "/"))
                .isInstanceOf(UrlFetchException.class)
                .hasMessageContaining("Refusing to fetch");
    }

    @Test
    void fetchRawReturnsTheResponseBodyOnSuccess() {
        stub("/page", 200, "<html><body>hello world</body></html>");

        String body = fetcher.fetchRaw(uriFor("/page"), HttpClient.newHttpClient());

        assertThat(body).contains("hello world");
    }

    @Test
    void fetchRawRefusesARedirectRatherThanFollowingIt() {
        server.createContext("/redirected", exchange -> {
            exchange.getResponseHeaders().add("Location", "http://example.com/elsewhere");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.start();

        assertThatThrownBy(() -> fetcher.fetchRaw(uriFor("/redirected"), HttpClient.newHttpClient()))
                .isInstanceOf(UrlFetchException.class)
                .hasMessageContaining("Redirects are not followed");
    }

    @Test
    void fetchRawSurfacesANonSuccessStatusRatherThanReturningItsBody() {
        stub("/missing", 404, "not found");

        assertThatThrownBy(() -> fetcher.fetchRaw(uriFor("/missing"), HttpClient.newHttpClient()))
                .isInstanceOf(UrlFetchException.class)
                .hasMessageContaining("404");
    }

    private URI uriFor(String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private void stub(String path, int status, String body) {
        server.createContext(path, exchange -> {
            byte[] payload = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, payload.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(payload);
            }
        });
        server.start();
    }
}
