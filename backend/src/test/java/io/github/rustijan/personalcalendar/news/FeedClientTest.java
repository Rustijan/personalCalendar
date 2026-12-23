package io.github.rustijan.personalcalendar.news;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Uses a small local server; real sites are never called. */
class FeedClientTest {

    private final FeedClient client = new FeedClient(new NewsProperties(
            NewsProperties.Mode.RSS, null, null, Duration.ofMillis(500), List.of()));
    private final CountDownLatch testFinished = new CountDownLatch(1);
    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.start();
    }

    @AfterEach
    void stopServer() {
        testFinished.countDown();
        server.stop(0);
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + server.getAddress().getPort() + path);
    }

    private void answer(String path, int status, byte[] body) {
        server.createContext(path, exchange -> {
            exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    @Test
    void downloadsAndFollowsRedirects() {
        answer("/new", 200, "ok".getBytes());
        server.createContext("/old", exchange -> {
            exchange.getResponseHeaders().add("Location", "/new");
            exchange.sendResponseHeaders(301, -1);
            exchange.close();
        });

        assertThat(client.download(url("/old"))).asString().isEqualTo("ok");
    }

    /** Found with the real Kommersant feed: it refuses requests without a general fallback. */
    @Test
    void acceptsAnyContentTypeAsAFallback() {
        server.createContext("/strict", exchange -> {
            boolean acceptsAny = exchange.getRequestHeaders().getFirst("Accept").contains("*/*");
            exchange.sendResponseHeaders(acceptsAny ? 200 : 406, -1);
            exchange.close();
        });

        assertThat(client.download(url("/strict"))).isEmpty();
    }

    @Test
    void errorStatusIsReported() {
        answer("/broken", 503, new byte[0]);

        assertThatThrownBy(() -> client.download(url("/broken")))
                .isInstanceOf(NewsSourceException.class).hasMessageContaining("503");
    }

    /** Headers arrive, the body never does: the time limit must still work. */
    @Test
    void slowBodyIsStopped() {
        server.createContext("/slow", exchange -> {
            exchange.sendResponseHeaders(200, 100);
            exchange.getResponseBody().write('a');
            exchange.getResponseBody().flush();
            try {
                testFinished.await();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        });

        assertThatThrownBy(() -> client.download(url("/slow")))
                .isInstanceOf(NewsSourceException.class).hasMessage("Источник не ответил вовремя.");
    }

    @Test
    void hugeAnswerIsStopped() {
        answer("/huge", 200, new byte[5_000_001]);

        assertThatThrownBy(() -> client.download(url("/huge"))).isInstanceOf(NewsSourceException.class);
    }

    @Test
    void unreachableServerIsReported() {
        URI url = url("/");
        server.stop(0);

        assertThatThrownBy(() -> client.download(url)).isInstanceOf(NewsSourceException.class);
    }
}
