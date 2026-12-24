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

import io.github.rustijan.personalcalendar.common.error.ApiException;
import io.github.rustijan.personalcalendar.news.NewsProvider.Source;
import io.github.rustijan.personalcalendar.news.NewsResponse.Article;
import io.github.rustijan.personalcalendar.news.NewsResponse.SourceState;
import io.github.rustijan.personalcalendar.personalization.FeedbackValue;
import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.FeedbackResult;
import io.github.rustijan.personalcalendar.personalization.PersonalizationService;
import io.github.rustijan.personalcalendar.personalization.Preferences;
import io.github.rustijan.personalcalendar.personalization.Score;
import io.github.rustijan.personalcalendar.personalization.Scoring;
import io.github.rustijan.personalcalendar.topic.TopicController.TopicResponse;
import org.springframework.stereotype.Service;

/** News from the database in the user's personal order. */
@Service
public class NewsService {

    static final int PER_TOPIC = 20;

    /** Most points first; equal points: the newer article, then the larger id. */
    private static final Comparator<Article> PERSONAL_ORDER = Comparator.comparingInt(Article::score)
            .thenComparing(Article::publishedAt)
            .thenComparingLong(Article::id)
            .reversed();

    private final NewsProvider provider;
    private final NewsRefresher refresher;
    private final NewsArticleRepository articles;
    private final NewsSourceStatusRepository statuses;
    private final PersonalizationService personalization;
    private final Clock clock;

    public NewsService(NewsProvider provider, NewsRefresher refresher, NewsArticleRepository articles,
                       NewsSourceStatusRepository statuses, PersonalizationService personalization, Clock clock) {
        this.provider = provider;
        this.refresher = refresher;
        this.articles = articles;
        this.statuses = statuses;
        this.personalization = personalization;
        this.clock = clock;
    }

    /** Not transactional on purpose: loading may wait for the publishers. */
    public NewsResponse forUser(long accountId) {
        refresher.refreshIfDue();

        // Only the current provider's sources: demo rows never mix with live news.
        Map<String, String> names = new LinkedHashMap<>();
        provider.sources().forEach(source -> names.put(source.code(), source.name()));
        Preferences user = personalization.preferences(accountId);
        Instant now = clock.instant();
        List<Article> ranked = articles.findNewestOfEachTopic(names.keySet(), now, PER_TOPIC).stream()
                .map(article -> toResponse(article, names.get(article.getSource()), user, now))
                .sorted(PERSONAL_ORDER)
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
        return new NewsResponse(provider.isDemo(), updatedAt, ranked, states);
    }

    public FeedbackResult mark(long accountId, long articleId, FeedbackValue value) {
        return personalization.mark(accountId, articleId, require(articleId).getTopic(), value);
    }

    public FeedbackResult unmark(long accountId, long articleId) {
        return personalization.unmark(accountId, articleId, require(articleId).getTopic());
    }

    private NewsArticle require(long articleId) {
        return articles.findWithTopic(articleId).orElseThrow(() -> ApiException.notFound("Новость не найдена."));
    }

    private static Article toResponse(NewsArticle article, String sourceName, Preferences user, Instant now) {
        Score score = Scoring.score(user, article.getId(), article.getTopic().getCode(), article.getCategory(),
                article.getPublishedAt(), now);
        return new Article(article.getId(), article.getTitle(), article.getDescription(), article.getUrl(),
                sourceName, new TopicResponse(article.getTopic().getCode(), article.getTopic().getName()),
                article.getPublishedAt(), user.feedback().get(article.getId()), score.total(), score);
    }

    private static SourceState toState(String name, NewsSourceStatus status) {
        return new SourceState(name, status.getLastSuccessAt(), status.getLastErrorAt(), status.getLastError());
    }
}
