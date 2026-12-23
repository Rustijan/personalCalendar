package io.github.rustijan.personalcalendar.news;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/** Replaces the real feeds in all integration tests. Two sources, "a" and "b". */
public class FakeNewsProvider implements NewsProvider {

    private final Map<String, Supplier<List<FetchedArticle>>> answers = new HashMap<>();
    final AtomicInteger calls = new AtomicInteger();

    public FakeNewsProvider() {
        reset();
    }

    void reset() {
        calls.set(0);
        answers.put("a", () -> {
            throw new NewsSourceException("Источник выключен в тесте.");
        });
        answers.put("b", answers.get("a"));
    }

    void answer(String source, Supplier<List<FetchedArticle>> answer) {
        answers.put(source, answer);
    }

    @Override
    public boolean isDemo() {
        return false;
    }

    @Override
    public List<Source> sources() {
        return List.of(new Source("a", "Первая газета"), new Source("b", "Вторая газета"));
    }

    @Override
    public List<FetchedArticle> fetch(Source source) {
        calls.incrementAndGet();
        return answers.get(source.code()).get();
    }
}
