package io.github.rustijan.personalcalendar.news;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface NewsArticleRepository extends Repository<NewsArticle, Long> {

    /**
     * The newest articles of every topic, not the newest overall: there are
     * twenty times more world news than car news, and the small topics would
     * never get a chance to be ranked. JOIN FETCH loads the topics in the same
     * query. Feeds sometimes list articles dated later today; they wait.
     */
    @Query("""
            SELECT a FROM NewsArticle a JOIN FETCH a.topic
            WHERE a.id IN (
                SELECT ranked.id FROM (
                    SELECT b.id AS id,
                           row_number() OVER (PARTITION BY b.topic.code
                                              ORDER BY b.publishedAt DESC, b.id DESC) AS place
                    FROM NewsArticle b
                    WHERE b.source IN :sources AND b.publishedAt <= :now) ranked
                WHERE ranked.place <= :perTopic)
            """)
    List<NewsArticle> findNewestOfEachTopic(Collection<String> sources, Instant now, int perTopic);

    @Query("SELECT a FROM NewsArticle a JOIN FETCH a.topic WHERE a.id = :id")
    Optional<NewsArticle> findWithTopic(long id);
}
