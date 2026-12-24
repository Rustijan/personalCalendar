package io.github.rustijan.personalcalendar.personalization;

import java.util.List;

import io.github.rustijan.personalcalendar.topic.TopicController.TopicResponse;
import jakarta.validation.constraints.NotNull;

/** Request and response bodies of the personalization API. */
public final class PersonalizationDtos {

    private PersonalizationDtos() {
    }

    public record FeedbackRequest(@NotNull(message = "Выберите отметку.") FeedbackValue value) {
    }

    /** What one mark changed, for a message such as «Спорт: 0 → −15». */
    public record FeedbackResult(TopicResponse topic, int weightBefore, int weightAfter) {
    }

    public record Overview(List<TopicResponse> interests, List<LearnedTopic> topics, int likes, int dislikes) {
    }

    /** A topic with at least one mark. */
    public record LearnedTopic(TopicResponse topic, int weight, int likes, int dislikes) {
    }
}
