package io.github.rustijan.personalcalendar.news;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.stereotype.Component;

/** Downloads a feed, with limits on time and size: the other side is not under our control. */
@Component
public class FeedClient {

    private static final long MAX_BYTES = 5_000_000;

    private final Duration timeout;
    private final HttpClient http;

    public FeedClient(NewsProperties properties) {
        this.timeout = properties.timeout();
        this.http = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public byte[] download(URI url) {
        HttpRequest request = HttpRequest.newBuilder(url)
                .header("User-Agent", "RssReader/1.0")
                // "*/*" is needed: Kommersant answers 406 to a list of XML types alone.
                .header("Accept", "application/rss+xml, application/xml, text/xml, */*;q=0.1")
                .build();
        CompletableFuture<HttpResponse<byte[]>> pending =
                http.sendAsync(request, BodyHandlers.limiting(BodyHandlers.ofByteArray(), MAX_BYTES));
        try {
            // Waiting here limits the whole answer. HttpRequest.timeout() would
            // stop counting once the headers arrive, so a slow body could hang.
            HttpResponse<byte[]> response = pending.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (response.statusCode() != 200) {
                throw new NewsSourceException("Источник ответил ошибкой " + response.statusCode() + ".");
            }
            return response.body();
        } catch (TimeoutException exception) {
            pending.cancel(true);
            throw new NewsSourceException("Источник не ответил вовремя.", exception);
        } catch (ExecutionException exception) {
            throw new NewsSourceException("Не удалось получить ответ источника.", exception.getCause());
        } catch (InterruptedException exception) {
            pending.cancel(true);
            Thread.currentThread().interrupt();
            throw new NewsSourceException("Загрузка прервана.", exception);
        }
    }
}
