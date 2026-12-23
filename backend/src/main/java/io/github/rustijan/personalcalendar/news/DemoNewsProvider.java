package io.github.rustijan.personalcalendar.news;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * Saved real headlines for running without internet: NEWS_MODE=demo.
 * The application never switches to it by itself. The source codes start with
 * "demo-", so these rows cannot appear among live news later.
 */
@Component
@ConditionalOnProperty(name = "news.mode", havingValue = "demo")
public class DemoNewsProvider implements NewsProvider {

    private static final String FILE = "content/demo-news.json";

    record DemoSource(String code, String name, List<FetchedArticle> articles) {
    }

    private final List<DemoSource> sources;

    public DemoNewsProvider(ObjectMapper json) throws IOException {
        try (InputStream file = new ClassPathResource(FILE).getInputStream()) {
            this.sources = List.of(json.readValue(file, DemoSource[].class));
        }
    }

    @Override
    public boolean isDemo() {
        return true;
    }

    @Override
    public List<Source> sources() {
        return sources.stream().map(source -> new Source(source.code(), source.name())).toList();
    }

    @Override
    public List<FetchedArticle> fetch(Source source) {
        return sources.stream()
                .filter(candidate -> candidate.code().equals(source.code()))
                .findFirst()
                .orElseThrow()
                .articles();
    }
}
