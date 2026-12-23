package io.github.rustijan.personalcalendar.news;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The settings from news-sources.yml. */
@ConfigurationProperties("news")
public record NewsProperties(
        Mode mode,
        Duration refreshAfter,
        Duration retryAfter,
        Duration timeout,
        List<Feed> sources) {

    public enum Mode { RSS, DEMO }

    /** @param topics topic code → the source's categories that belong to it */
    public record Feed(String code, String name, URI url, Map<String, List<String>> topics) {

        /** The same mapping the other way round: category → topic code. */
        Map<String, String> topicByCategory() {
            Map<String, String> result = new HashMap<>();
            topics.forEach((topic, categories) ->
                    categories.forEach(category -> result.put(category, topic)));
            return result;
        }
    }
}
