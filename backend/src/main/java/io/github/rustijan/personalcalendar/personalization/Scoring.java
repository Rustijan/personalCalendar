package io.github.rustijan.personalcalendar.personalization;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/**
 * The scoring formula (spec, section 10). Pure functions: no database and no
 * clock, so every number here can be checked by a simple test.
 */
public final class Scoring {

    static final int INTEREST = 40;
    static final int LIKE = 10;
    static final int DISLIKE = -15;
    /** Three dislikes (-45) outweigh an interest (+40), so behaviour can override an old setting. */
    static final int MIN_WEIGHT = -45;
    static final int MAX_WEIGHT = 30;
    static final int DISLIKED_ARTICLE = -50;
    static final int FRESH = 20;
    static final Duration FRESH_FOR = Duration.ofDays(3);
    static final int AGE_RULE = -30;
    public static final int ADULT_AGE = 18;

    /** Crime and accident news, by the publishers' own category names. */
    static final Set<String> HARSH_CATEGORIES = Set.of("Силовые структуры", "Происшествия");

    private Scoring() {
    }

    /**
     * The weight of a topic, always from all current marks. Adding and
     * subtracting on every click would drift once a limit is reached.
     */
    public static int topicWeight(int likes, int dislikes) {
        return Math.clamp((long) likes * LIKE + (long) dislikes * DISLIKE, MIN_WEIGHT, MAX_WEIGHT);
    }

    public static Score score(Preferences user, long articleId, String topicCode, String category,
                              Instant publishedAt, Instant now) {
        return new Score(
                user.interests().contains(topicCode) ? INTEREST : 0,
                user.topicWeights().getOrDefault(topicCode, 0),
                freshness(publishedAt, now),
                user.feedback().get(articleId) == FeedbackValue.DISLIKE ? DISLIKED_ARTICLE : 0,
                user.minor() && HARSH_CATEGORIES.contains(category) ? AGE_RULE : 0);
    }

    /** 20 points when new, falling evenly to 0 after three days. */
    static int freshness(Instant publishedAt, Instant now) {
        double age = (double) Duration.between(publishedAt, now).toMillis() / FRESH_FOR.toMillis();
        return (int) Math.max(0, Math.round(FRESH * (1 - age)));
    }
}
