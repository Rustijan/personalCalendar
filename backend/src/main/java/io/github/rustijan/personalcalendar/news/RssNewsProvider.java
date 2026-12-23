package io.github.rustijan.personalcalendar.news;

import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Real news from the feeds in news-sources.yml. Used unless NEWS_MODE=demo. */
@Component
@ConditionalOnProperty(name = "news.mode", havingValue = "rss")
public class RssNewsProvider implements NewsProvider {

    private final NewsProperties properties;
    private final FeedClient client;

    public RssNewsProvider(NewsProperties properties, FeedClient client) {
        this.properties = properties;
        this.client = client;
    }

    @Override
    public boolean isDemo() {
        return false;
    }

    @Override
    public List<Source> sources() {
        return properties.sources().stream()
                .map(feed -> new Source(feed.code(), feed.name()))
                .toList();
    }

    @Override
    public List<FetchedArticle> fetch(Source source) {
        NewsProperties.Feed feed = properties.sources().stream()
                .filter(candidate -> candidate.code().equals(source.code()))
                .findFirst()
                .orElseThrow();
        return FeedParser.parse(client.download(feed.url()), feed.topicByCategory());
    }
}
