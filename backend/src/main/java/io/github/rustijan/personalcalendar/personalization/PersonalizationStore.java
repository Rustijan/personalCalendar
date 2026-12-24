package io.github.rustijan.personalcalendar.personalization;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** SQL for marks and topic weights. Transactions are opened by PersonalizationService. */
@Component
class PersonalizationStore {

    record TopicMarks(String topicCode, int likes, int dislikes) {
    }

    private final JdbcTemplate jdbc;

    PersonalizationStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Makes changes of one user wait for each other until the transaction ends.
     * Without it, two quick marks could each calculate the weight without
     * seeing the other one, and the last to finish would save a wrong value.
     */
    void lockProfile(long profileId) {
        jdbc.queryForObject("SELECT id FROM profile WHERE id = ? FOR UPDATE", Long.class, profileId);
    }

    Map<Long, FeedbackValue> feedback(long profileId) {
        Map<Long, FeedbackValue> result = new HashMap<>();
        jdbc.query("SELECT article_id, value FROM news_feedback WHERE profile_id = ?",
                row -> {
                    result.put(row.getLong("article_id"), FeedbackValue.valueOf(row.getString("value")));
                }, profileId);
        return result;
    }

    Map<String, Integer> weights(long profileId) {
        Map<String, Integer> result = new HashMap<>();
        jdbc.query("SELECT topic_code, weight FROM topic_weight WHERE profile_id = ?",
                row -> {
                    result.put(row.getString("topic_code"), row.getInt("weight"));
                }, profileId);
        return result;
    }

    List<TopicMarks> marksByTopic(long profileId) {
        return jdbc.query("""
                SELECT a.topic_code,
                       count(*) FILTER (WHERE f.value = 'LIKE') AS likes,
                       count(*) FILTER (WHERE f.value = 'DISLIKE') AS dislikes
                FROM news_feedback f JOIN news_article a ON a.id = f.article_id
                WHERE f.profile_id = ?
                GROUP BY a.topic_code
                """,
                (row, number) -> new TopicMarks(
                        row.getString("topic_code"), row.getInt("likes"), row.getInt("dislikes")),
                profileId);
    }

    void saveFeedback(long profileId, long articleId, FeedbackValue value, Instant now) {
        jdbc.update("""
                INSERT INTO news_feedback (profile_id, article_id, value, updated_at) VALUES (?, ?, ?, ?)
                ON CONFLICT (profile_id, article_id) DO UPDATE SET
                    value = EXCLUDED.value, updated_at = EXCLUDED.updated_at
                """, profileId, articleId, value.name(), Timestamp.from(now));
    }

    void deleteFeedback(long profileId, long articleId) {
        jdbc.update("DELETE FROM news_feedback WHERE profile_id = ? AND article_id = ?", profileId, articleId);
    }

    void replaceWeights(long profileId, Map<String, Integer> weights, Instant now) {
        jdbc.update("DELETE FROM topic_weight WHERE profile_id = ?", profileId);
        weights.forEach((topicCode, weight) -> jdbc.update(
                "INSERT INTO topic_weight (profile_id, topic_code, weight, updated_at) VALUES (?, ?, ?, ?)",
                profileId, topicCode, weight, Timestamp.from(now)));
    }

    void deleteAll(long profileId) {
        jdbc.update("DELETE FROM news_feedback WHERE profile_id = ?", profileId);
        jdbc.update("DELETE FROM topic_weight WHERE profile_id = ?", profileId);
    }
}
