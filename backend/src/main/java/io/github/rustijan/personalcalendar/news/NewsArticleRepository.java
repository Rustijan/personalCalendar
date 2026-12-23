package io.github.rustijan.personalcalendar.news;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface NewsArticleRepository extends Repository<NewsArticle, Long> {

    /**
     * Newest first. JOIN FETCH loads the topics in the same query. Feeds
     * sometimes list articles dated later today; they wait until that time.
     */
    @Query("""
            SELECT a FROM NewsArticle a JOIN FETCH a.topic
            WHERE a.source IN :sources AND a.publishedAt <= :now
            ORDER BY a.publishedAt DESC, a.id DESC
            """)
    List<NewsArticle> findLatest(Collection<String> sources, Instant now, Limit limit);
}
