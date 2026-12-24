package io.github.rustijan.personalcalendar.personalization;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScoringTest {

    private static final Instant NOW = Instant.parse("2026-06-15T09:00:00Z");
    private static final Preferences NOTHING_KNOWN = new Preferences(Set.of(), Map.of(), Map.of(), false);

    private static Score score(Preferences user, String topic, String category, int daysOld) {
        return Scoring.score(user, 1, topic, category, NOW.minus(Duration.ofDays(daysOld)), NOW);
    }

    @ParameterizedTest(name = "{0} likes, {1} dislikes -> {2}")
    @CsvSource({
            "0, 0, 0", "1, 0, 10", "0, 1, -15", "3, 2, 0", "2, 1, 5",
            // Limits
            "3, 0, 30", "4, 0, 30", "0, 3, -45", "0, 4, -45",
            // The sum is limited once at the end, not after every mark.
            "10, 4, 30", "6, 4, 0",
    })
    void topicWeightComesFromAllMarks(int likes, int dislikes, int expected) {
        assertThat(Scoring.topicWeight(likes, dislikes)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0} hours old -> {1}")
    @CsvSource({"0, 20", "24, 13", "48, 7", "70, 1", "71, 0", "72, 0", "2000, 0"})
    void freshnessFallsToZeroInThreeDays(int hours, int expected) {
        assertThat(Scoring.freshness(NOW.minus(Duration.ofHours(hours)), NOW)).isEqualTo(expected);
    }

    /** The table in the spec, section 10. */
    @Test
    void exampleFromTheSpecification() {
        Preferences before = new Preferences(Set.of("TECH", "SCIENCE"), Map.of(), Map.of(), false);
        assertThat(score(before, "TECH", "", 1).total()).isEqualTo(53);
        assertThat(score(before, "SCIENCE", "", 2).total()).isEqualTo(47);
        assertThat(score(before, "BUSINESS", "", 0).total()).isEqualTo(20);

        Preferences after = new Preferences(before.interests(), Map.of("TECH", -15),
                Map.of(99L, FeedbackValue.DISLIKE), false);
        assertThat(score(after, "TECH", "", 1)).isEqualTo(new Score(40, -15, 13, 0, 0));
        assertThat(score(after, "TECH", "", 1).total()).isEqualTo(38);
    }

    @Test
    void threeDislikesOutweighAnInterest() {
        Preferences user = new Preferences(Set.of("SPORT"), Map.of("SPORT", Scoring.topicWeight(0, 3)), Map.of(), false);

        assertThat(score(user, "SPORT", "", 0).total()).isLessThan(score(user, "AUTO", "", 0).total());
    }

    @Test
    void onlyADislikeChangesTheArticleItself() {
        Preferences disliked = new Preferences(Set.of(), Map.of(), Map.of(1L, FeedbackValue.DISLIKE), false);
        Preferences liked = new Preferences(Set.of(), Map.of(), Map.of(1L, FeedbackValue.LIKE), false);

        assertThat(score(disliked, "SPORT", "", 3).feedback()).isEqualTo(-50);
        assertThat(score(liked, "SPORT", "", 3).feedback()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"Силовые структуры, -30", "Происшествия, -30", "Россия, 0"})
    void ageRuleLowersHarshNewsForMinorsOnly(String category, int expected) {
        Preferences minor = new Preferences(Set.of(), Map.of(), Map.of(), true);

        assertThat(score(minor, "SOCIETY", category, 0).ageRule()).isEqualTo(expected);
        assertThat(score(NOTHING_KNOWN, "SOCIETY", category, 0).ageRule()).isZero();
    }
}
