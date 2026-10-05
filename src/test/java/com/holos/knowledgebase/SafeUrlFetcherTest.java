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
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import okhttp3.Dns;
import okhttp3.OkHttpClient;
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
        fetcher = new SafeUrlFetcher();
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
                .hasMessageContaining("Refusing a private");
    }

    @Test
    void fetchRawReturnsTheResponseBodyOnSuccess() {
        stub("/page", 200, "<html><body>hello world</body></html>");

        String body = fetcher.fetchRaw(uriFor("/page"), stubClient());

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

        assertThatThrownBy(() -> fetcher.fetchRaw(uriFor("/redirected"), stubClient()))
                .isInstanceOf(UrlFetchException.class)
                .hasMessageContaining("Redirects are not followed");
    }

    @Test
    void fetchRawSurfacesANonSuccessStatusRatherThanReturningItsBody() {
        stub("/missing", 404, "not found");

        assertThatThrownBy(() -> fetcher.fetchRaw(uriFor("/missing"), stubClient()))
                .isInstanceOf(UrlFetchException.class)
                .hasMessageContaining("404");
    }

    /** A client with no address guard, pointed at the loopback stub; the guard itself is tested separately. */
    private OkHttpClient stubClient() {
        return SafeUrlFetcher.clientFor(Dns.SYSTEM);
    }

    @Test
    void aNameThatResolvesToAnyPrivateAddressIsRefusedEvenIfAnotherAnswerIsPublic() throws Exception {
        Dns mixed = host -> List.of(InetAddress.getByName("8.8.8.8"), InetAddress.getByName("10.0.0.5"));
        assertThatThrownBy(() -> SafeUrlFetcher.guardedDns(mixed).lookup("example.test"))
                .isInstanceOf(UnknownHostException.class);
    }

    @Test
    void rebindingHostIsRefusedOnTheLookupThatActuallyOpensTheConnection() throws Exception {
        // First answer public, second private: the guard sits in the resolver the socket uses, so
        // whichever lookup feeds the connection is the one that is checked.
        AtomicInteger calls = new AtomicInteger();
        Dns rebinding = host -> calls.getAndIncrement() == 0
                ? List.of(InetAddress.getByName("93.184.216.34"))
                : List.of(InetAddress.getByName("169.254.169.254"));
        Dns guarded = SafeUrlFetcher.guardedDns(rebinding);
        assertThat(guarded.lookup("rebind.test")).hasSize(1);
        assertThatThrownBy(() -> guarded.lookup("rebind.test")).isInstanceOf(UnknownHostException.class);
    }

    @Test
    void anEmptyResolutionIsRefused() {
        assertThatThrownBy(() -> SafeUrlFetcher.guardedDns(host -> List.of()).lookup("nothing.test"))
                .isInstanceOf(UnknownHostException.class);
    }

    @Test
    void credentialsInTheUrlAreRejected() {
        assertThatThrownBy(() -> fetcher.fetch("http://user:pw@example.com/"))
                .isInstanceOf(UrlFetchException.class).hasMessageContaining("credentials");
    }

    @Test
    void numericAndOctalSpellingsOfLoopbackAreStillBlocked() {
        for (String url : List.of("http://2130706433/", "http://0x7f000001/", "http://0177.0.0.1/", "http://127.1/",
                "http://[::1]/", "http://[::ffff:127.0.0.1]/", "http://[::ffff:169.254.169.254]/", "http://0/")) {
            assertThatThrownBy(() -> fetcher.fetch(url)).as(url).isInstanceOf(UrlFetchException.class);
        }
    }

    @Test
    void aResponseOverTheSizeLimitIsRefusedRatherThanBuffered() {
        byte[] big = new byte[SafeUrlFetcher.MAX_BODY_BYTES + 10];
        java.util.Arrays.fill(big, (byte) 'a');
        server.createContext("/big", exchange -> {
            exchange.sendResponseHeaders(200, big.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(big);
            }
        });
        server.start();
        assertThatThrownBy(() -> fetcher.fetchRaw(uriFor("/big"), stubClient()))
                .isInstanceOf(UrlFetchException.class).hasMessageContaining("limit");
    }

    @Test
    void aChunkedResponseCannotEvadeTheSizeLimit() {
        server.createContext("/chunked", exchange -> {
            exchange.sendResponseHeaders(200, 0); // 0 = chunked, no declared length
            try (OutputStream out = exchange.getResponseBody()) {
                byte[] block = new byte[64 * 1024];
                for (int i = 0; i < 40; i++) {
                    out.write(block);
                }
            } catch (IOException ignored) {
                // the client hanging up once it has refused is expected
            }
        });
        server.start();
        assertThatThrownBy(() -> fetcher.fetchRaw(uriFor("/chunked"), stubClient()))
                .isInstanceOf(UrlFetchException.class).hasMessageContaining("limit");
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
