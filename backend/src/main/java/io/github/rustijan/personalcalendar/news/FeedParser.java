package io.github.rustijan.personalcalendar.news;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.SyndFeedInput;
import org.springframework.web.util.HtmlUtils;
import org.xml.sax.InputSource;

import io.github.rustijan.personalcalendar.news.NewsProvider.FetchedArticle;

/** Turns RSS bytes into clean articles. Unusable items are skipped, not guessed. */
final class FeedParser {

    /**
     * Title and description together. We show a short excerpt with the source
     * and a link, never the article (docs/PHASE_4.md, section 3).
     */
    static final int MAX_TEXT = 300;

    private static final int MAX_URL = 1000;

    private FeedParser() {
    }

    static List<FetchedArticle> parse(byte[] xml, Map<String, String> topicByCategory) {
        SyndFeed feed;
        try {
            // ROME rejects DOCTYPE by default, which blocks attacks through XML
            // entities. InputSource finds the encoding from the XML itself.
            feed = new SyndFeedInput().build(new InputSource(new ByteArrayInputStream(xml)));
        } catch (FeedException | IllegalArgumentException exception) {
            throw new NewsSourceException("Ответ источника не похож на RSS.", exception);
        }

        // Keyed by id: an article repeated in the feed is kept once.
        Map<String, FetchedArticle> articles = new LinkedHashMap<>();
        for (SyndEntry entry : feed.getEntries()) {
            toArticle(entry, topicByCategory)
                    .ifPresent(article -> articles.putIfAbsent(article.externalId(), article));
        }
        if (articles.isEmpty()) {
            throw new NewsSourceException("Источник не прислал подходящих новостей.");
        }
        return List.copyOf(articles.values());
    }

    private static Optional<FetchedArticle> toArticle(SyndEntry entry, Map<String, String> topicByCategory) {
        String title = shorten(cleanText(entry.getTitle()), MAX_TEXT);
        String url = entry.getLink() == null ? "" : entry.getLink().trim();
        String category = entry.getCategories().stream()
                .map(value -> cleanText(value.getName()))
                .filter(topicByCategory::containsKey)
                .findFirst()
                .orElse(null);
        // Without a date an article could only be shown with an invented one.
        if (title.isEmpty() || category == null || entry.getPublishedDate() == null || !isSafeLink(url)) {
            return Optional.empty();
        }
        String guid = entry.getUri() == null ? "" : entry.getUri().trim();
        String externalId = guid.isEmpty() || guid.length() > MAX_URL ? url : guid;
        String description = entry.getDescription() == null ? "" : cleanText(entry.getDescription().getValue());
        return Optional.of(new FetchedArticle(
                externalId,
                topicByCategory.get(category),
                category,
                title,
                shorten(description, MAX_TEXT - title.length()),
                url,
                entry.getPublishedDate().toInstant()));
    }

    /** Only web links: "javascript:..." in a feed must never become a link on our page. */
    static boolean isSafeLink(String url) {
        if (url.length() > MAX_URL) {
            return false;
        }
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null && ("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()));
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    /** "<p>Курс&nbsp;<b>вырос</b></p>" → "Курс вырос" */
    static String cleanText(String html) {
        if (html == null) {
            return "";
        }
        String withoutTags = html.replaceAll("<[^>]*>", " ");
        return HtmlUtils.htmlUnescape(withoutTags).replaceAll("[\\s\\u00A0]+", " ").trim();
    }

    /** Cuts at a word boundary and adds "…". */
    static String shorten(String text, int max) {
        if (text.length() <= max) {
            return text;
        }
        if (max < 20) {
            return "";
        }
        int space = text.lastIndexOf(' ', max - 1);
        return text.substring(0, space > 0 ? space : max - 1) + "…";
    }
}
