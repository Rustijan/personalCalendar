package io.github.rustijan.personalcalendar.news;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import io.github.rustijan.personalcalendar.news.NewsProvider.FetchedArticle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Saves the result of loading one source. Each call is one short transaction. */
@Component
public class NewsStore {

    static final Duration KEEP = Duration.ofDays(30);

    /** Hundreds of rows at once: one batch instead of a SELECT and INSERT per article. */
    private static final String UPSERT = """
            INSERT INTO news_article
                (source, external_id, topic_code, category, title, description, url, published_at, fetched_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (source, external_id) DO UPDATE SET
                topic_code = EXCLUDED.topic_code, category = EXCLUDED.category, title = EXCLUDED.title,
                description = EXCLUDED.description, url = EXCLUDED.url,
                published_at = EXCLUDED.published_at, fetched_at = EXCLUDED.fetched_at
            """;

    private final JdbcTemplate jdbc;
    private final NewsSourceStatusRepository statuses;

    public NewsStore(JdbcTemplate jdbc, NewsSourceStatusRepository statuses) {
        this.jdbc = jdbc;
        this.statuses = statuses;
    }

    @Transactional
    public void saveSuccess(String source, List<FetchedArticle> articles, Instant now) {
        jdbc.batchUpdate(UPSERT, articles, 100, (row, article) -> {
            row.setString(1, source);
            row.setString(2, article.externalId());
            row.setString(3, article.topicCode());
            row.setString(4, article.category());
            row.setString(5, article.title());
            row.setString(6, article.description());
            row.setString(7, article.url());
            row.setTimestamp(8, Timestamp.from(article.publishedAt()));
            row.setTimestamp(9, Timestamp.from(now));
        });
        // By loading date, not publication date: saved demo headlines grow old
        // but are loaded again, while live articles soon leave their feed.
        // Marked articles stay: the user's topic weights are calculated from them.
        jdbc.update("""
                DELETE FROM news_article a WHERE a.fetched_at < ?
                AND NOT EXISTS (SELECT 1 FROM news_feedback f WHERE f.article_id = a.id)
                """, Timestamp.from(now.minus(KEEP)));
        NewsSourceStatus status = statusOf(source);
        status.succeeded(now);
        statuses.save(status);
    }

    @Transactional
    public void saveFailure(String source, String message, Instant now) {
        NewsSourceStatus status = statusOf(source);
        status.failed(now, message);
        statuses.save(status);
    }

    private NewsSourceStatus statusOf(String source) {
        return statuses.findById(source).orElseGet(() -> new NewsSourceStatus(source));
    }
}
