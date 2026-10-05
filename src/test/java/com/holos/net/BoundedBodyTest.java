package com.holos.net;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import org.junit.jupiter.api.Test;

class BoundedBodyTest {

    private String get(HttpServer server, String path, int limit) throws Exception {
        server.start();
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path)).build();
        try {
            return HttpClient.newHttpClient().send(request, BoundedBody.ofString(limit)).body();
        } finally {
            server.stop(0);
        }
    }

    @Test
    void readsABodyWithinTheLimit() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", ex -> { byte[] b = "hello".getBytes(); ex.sendResponseHeaders(200, b.length); try (OutputStream o = ex.getResponseBody()) { o.write(b); } });
        assertThat(get(server, "/ok", 100)).isEqualTo("hello");
    }

    @Test
    void refusesADeclaredOversizeBodyAndAChunkedOne() throws Exception {
        for (long declared : new long[] {5000, 0}) {
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/big", ex -> {
                ex.sendResponseHeaders(200, declared);
                try (OutputStream o = ex.getResponseBody()) { o.write(new byte[5000]); } catch (IOException ignored) { }
            });
            assertThatThrownBy(() -> get(server, "/big", 1000)).isInstanceOf(IOException.class);
        }
    }
}
