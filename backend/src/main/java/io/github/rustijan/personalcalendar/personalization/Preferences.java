package io.github.rustijan.personalcalendar.personalization;

import java.util.Map;
import java.util.Set;

/**
 * Everything about one user that affects the news order.
 *
 * @param interests    codes of the topics chosen in the profile
 * @param topicWeights learned points per topic code; topics without marks are absent
 * @param feedback     the user's marks by article id
 * @param minor        under 18 today
 */
public record Preferences(Set<String> interests, Map<String, Integer> topicWeights,
                          Map<Long, FeedbackValue> feedback, boolean minor) {
}
