package io.github.rustijan.personalcalendar.personalization;

/** The points of one article, signal by signal. The interface shows them as the explanation. */
public record Score(int interest, int topicWeight, int freshness, int feedback, int ageRule) {

    public int total() {
        return interest + topicWeight + freshness + feedback + ageRule;
    }
}
