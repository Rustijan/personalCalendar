package io.github.rustijan.personalcalendar.news;

import java.time.Instant;
import java.util.List;

/**
 * Where news comes from. RssNewsProvider asks the real feeds; DemoNewsProvider
 * reads saved headlines. The rest of the application does not know which is used.
 */
public interface NewsProvider {

    /** @param code stored with every article; @param name shown to the user */
    record Source(String code, String name) {
    }

    /** One cleaned article, ready to be saved. */
    record FetchedArticle(String externalId, String topicCode, String category, String title,
                          String description, String url, Instant publishedAt) {
    }

    /** True if the news is sample data; the interface then shows a permanent banner. */
    boolean isDemo();

    List<Source> sources();

    /** @throws NewsSourceException if this source gave no usable news */
    List<FetchedArticle> fetch(Source source);
}
