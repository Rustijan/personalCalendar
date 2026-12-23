package io.github.rustijan.personalcalendar.news;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.github.rustijan.personalcalendar.news.NewsProvider.FetchedArticle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ClassPathResource;

class FeedParserTest {

    private static final Map<String, String> TOPICS = Map.of("Спорт", "SPORT", "Наука и техника", "SCIENCE");

    private static List<FetchedArticle> parse(String xml) {
        return FeedParser.parse(xml.getBytes(StandardCharsets.UTF_8), TOPICS);
    }

    @Test
    void keepsOnlyUsableArticlesAndRemovesDuplicates() throws IOException {
        byte[] xml = new ClassPathResource("rss/sample.xml").getContentAsByteArray();

        List<FetchedArticle> articles = FeedParser.parse(xml, TOPICS);

        // Skipped: the repeat, the javascript: link, no date, unknown category.
        assertThat(articles).extracting(FetchedArticle::externalId)
                .containsExactly("https://example.org/1", "https://example.org/5");
        FetchedArticle first = articles.getFirst();
        assertThat(first.title()).isEqualTo("Команда «Север» выиграла");
        assertThat(first.description()).startsWith("Счёт 3:1").doesNotContain("<");
        assertThat(first.topicCode()).isEqualTo("SPORT");
        assertThat(first.category()).isEqualTo("Спорт");
        assertThat(first.publishedAt()).isEqualTo(Instant.parse("2026-06-15T08:00:00Z"));
    }

    @Test
    void acceptsAByteOrderMarkAtTheStart() throws IOException {
        // Kommersant's feed starts with one.
        String xml = new ClassPathResource("rss/sample.xml").getContentAsString(StandardCharsets.UTF_8);

        assertThat(parse("\uFEFF" + xml)).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "<html><body>Проверка браузера</body></html>", "<rss version=\"2.0\"><channel><item>"})
    void brokenAnswersAreReported(String body) {
        assertThatThrownBy(() -> parse(body))
                .isInstanceOf(NewsSourceException.class)
                .hasMessage("Ответ источника не похож на RSS.");
    }

    @Test
    void emptyFeedIsReported() {
        assertThatThrownBy(() -> parse("<rss version=\"2.0\"><channel><title>Т</title></channel></rss>"))
                .isInstanceOf(NewsSourceException.class)
                .hasMessage("Источник не прислал подходящих новостей.");
    }

    @Test
    void xmlEntitiesCannotReadFiles() {
        assertThatThrownBy(() -> parse("""
                <!DOCTYPE rss [<!ENTITY file SYSTEM "file:///etc/passwd">]>
                <rss version="2.0"><channel><title>&file;</title></channel></rss>"""))
                .isInstanceOf(NewsSourceException.class);
    }

    @Test
    void longTextIsCutAtAWord() {
        assertThat(FeedParser.shorten("коротко", 300)).isEqualTo("коротко");
        String cut = FeedParser.shorten("слово ".repeat(100), 50);
        assertThat(cut).hasSizeLessThanOrEqualTo(50).endsWith("слово…");
        assertThat(FeedParser.shorten("a".repeat(400), 300)).hasSize(300);
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "data:text/html,x", "ftp://example.org", "/news/1", "https://", "h ttp"})
    void unsafeLinksAreRejected(String url) {
        assertThat(FeedParser.isSafeLink(url)).isFalse();
    }
}
