package io.github.rustijan.personalcalendar.news;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Collectors;

import io.github.rustijan.personalcalendar.news.NewsProvider.Source;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Loads sources whose saved news is too old. Runs when someone opens the news,
 * so an unused application does not keep asking the publishers.
 */
@Component
public class NewsRefresher {

    private static final Logger log = LoggerFactory.getLogger(NewsRefresher.class);

    private final NewsProvider provider;
    private final NewsProperties properties;
    private final NewsStore store;
    private final NewsSourceStatusRepository statuses;
    private final Clock clock;

    public NewsRefresher(NewsProvider provider, NewsProperties properties, NewsStore store,
                         NewsSourceStatusRepository statuses, Clock clock) {
        this.provider = provider;
        this.properties = properties;
        this.store = store;
        this.statuses = statuses;
        this.clock = clock;
    }

    /**
     * "synchronized": if several users arrive at once, the first one loads and
     * the others wait, then find that nothing is due. There is no transaction
     * here, so no database connection is held while waiting for a publisher.
     */
    public synchronized void refreshIfDue() {
        Instant now = clock.instant();
        Map<String, NewsSourceStatus> known = statuses.findAll().stream()
                .collect(Collectors.toMap(NewsSourceStatus::getSource, Function.identity()));
        List<Source> due = provider.sources().stream()
                .filter(source -> !known.containsKey(source.code()) || known.get(source.code())
                        .isDue(now, properties.refreshAfter(), properties.retryAfter()))
                .toList();
        if (due.isEmpty()) {
            return;
        }
        // One thread per source: a slow source does not delay the other.
        // Closing the executor waits for all of them.
        List<Future<?>> loads;
        try (ExecutorService threads = Executors.newVirtualThreadPerTaskExecutor()) {
            loads = due.stream().<Future<?>>map(source -> threads.submit(() -> load(source))).toList();
        }
        for (Future<?> load : loads) {
            // Source failures are saved by load(). What is left is our own
            // problem, such as a lost database, and must not be hidden.
            if (load.state() == Future.State.FAILED) {
                throw load.exceptionNow() instanceof RuntimeException exception
                        ? exception
                        : new IllegalStateException(load.exceptionNow());
            }
        }
    }

    private void load(Source source) {
        List<NewsProvider.FetchedArticle> articles;
        try {
            articles = provider.fetch(source);
        } catch (NewsSourceException exception) {
            log.warn("News source {} failed: {} ({})", source.code(), exception.getMessage(),
                    String.valueOf(exception.getCause()));
            store.saveFailure(source.code(), exception.getMessage(), clock.instant());
            return;
        } catch (RuntimeException exception) {
            log.error("News source {} failed unexpectedly", source.code(), exception);
            store.saveFailure(source.code(), "Не удалось обработать ответ источника.", clock.instant());
            return;
        }
        store.saveSuccess(source.code(), articles, clock.instant());
    }
}
