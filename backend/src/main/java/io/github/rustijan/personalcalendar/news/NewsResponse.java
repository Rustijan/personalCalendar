package io.github.rustijan.personalcalendar.news;

import java.time.Instant;
import java.util.List;

import io.github.rustijan.personalcalendar.topic.TopicController.TopicResponse;

/**
 * @param demo      saved sample headlines instead of live news
 * @param updatedAt the latest successful loading of any source; null if there was none
 */
public record NewsResponse(boolean demo, Instant updatedAt, List<Article> articles, List<SourceState> sources) {

    public record Article(long id, String title, String description, String url, String sourceName,
                          TopicResponse topic, Instant publishedAt) {
    }

    /** @param error why the latest attempt failed; null if it succeeded */
    public record SourceState(String name, Instant lastSuccessAt, Instant lastErrorAt, String error) {
    }
}
