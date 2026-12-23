package io.github.rustijan.personalcalendar.news;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import io.github.rustijan.personalcalendar.news.NewsProvider.Source;
import io.github.rustijan.personalcalendar.news.NewsResponse.Article;
import io.github.rustijan.personalcalendar.news.NewsResponse.SourceState;
import io.github.rustijan.personalcalendar.topic.TopicController.TopicResponse;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

/** Newest news from the database. Phase 5 replaces the order with a personal one. */
@Service
public class NewsService {

    static final int MAX_ARTICLES = 60;

    private final NewsProvider provider;
    private final NewsRefresher refresher;
    private final NewsArticleRepository articles;
    private final NewsSourceStatusRepository statuses;
    private final Clock clock;

    public NewsService(NewsProvider provider, NewsRefresher refresher, NewsArticleRepository articles,
                       NewsSourceStatusRepository statuses, Clock clock) {
        this.provider = provider;
        this.refresher = refresher;
        this.articles = articles;
        this.statuses = statuses;
        this.clock = clock;
    }

    /** Not transactional on purpose: loading may wait for the publishers. */
    public NewsResponse latest() {
        refresher.refreshIfDue();

        // Only the current provider's sources: demo rows never mix with live news.
        Map<String, String> names = new LinkedHashMap<>();
        provider.sources().forEach(source -> names.put(source.code(), source.name()));
        List<Article> latest = articles
                .findLatest(names.keySet(), clock.instant(), Limit.of(MAX_ARTICLES)).stream()
                .map(article -> toResponse(article, names.get(article.getSource())))
                .toList();

        Map<String, NewsSourceStatus> known = statuses.findAllById(names.keySet()).stream()
                .collect(Collectors.toMap(NewsSourceStatus::getSource, Function.identity()));
        List<SourceState> states = provider.sources().stream()
                .map(Source::code)
                .filter(known::containsKey)
                .map(code -> toState(names.get(code), known.get(code)))
                .toList();
        Instant updatedAt = states.stream()
                .map(SourceState::lastSuccessAt)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
        return new NewsResponse(provider.isDemo(), updatedAt, latest, states);
    }

    private static Article toResponse(NewsArticle article, String sourceName) {
        return new Article(article.getId(), article.getTitle(), article.getDescription(), article.getUrl(),
                sourceName, new TopicResponse(article.getTopic().getCode(), article.getTopic().getName()),
                article.getPublishedAt());
    }

    private static SourceState toState(String name, NewsSourceStatus status) {
        return new SourceState(name, status.getLastSuccessAt(), status.getLastErrorAt(), status.getLastError());
    }
}
