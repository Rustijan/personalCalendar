package io.github.rustijan.personalcalendar.personalization;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.LongConsumer;
import java.util.stream.Collectors;

import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.FeedbackResult;
import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.LearnedTopic;
import io.github.rustijan.personalcalendar.personalization.PersonalizationDtos.Overview;
import io.github.rustijan.personalcalendar.personalization.PersonalizationStore.TopicMarks;
import io.github.rustijan.personalcalendar.profile.BirthDateRules;
import io.github.rustijan.personalcalendar.profile.Profile;
import io.github.rustijan.personalcalendar.profile.ProfileService;
import io.github.rustijan.personalcalendar.topic.Topic;
import io.github.rustijan.personalcalendar.topic.TopicController.TopicResponse;
import io.github.rustijan.personalcalendar.topic.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Learns from marks and tells the news feature what the user prefers.
 * The news package uses this one, never the other way round.
 */
@Service
public class PersonalizationService {

    private final PersonalizationStore store;
    private final ProfileService profiles;
    private final TopicRepository topics;
    private final Clock clock;

    public PersonalizationService(PersonalizationStore store, ProfileService profiles, TopicRepository topics,
                                  Clock clock) {
        this.store = store;
        this.profiles = profiles;
        this.topics = topics;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Preferences preferences(long accountId) {
        Profile profile = profiles.require(accountId);
        int age = BirthDateRules.ageOn(profile.getBirthDate(), profiles.today(profile));
        return new Preferences(
                codes(profile.getInterests()),
                store.weights(profile.getId()),
                store.feedback(profile.getId()),
                age < Scoring.ADULT_AGE);
    }

    /** Saving the same mark again changes nothing; the opposite mark replaces it. */
    @Transactional
    public FeedbackResult mark(long accountId, long articleId, Topic topic, FeedbackValue value) {
        return change(accountId, topic,
                profileId -> store.saveFeedback(profileId, articleId, value, clock.instant()));
    }

    @Transactional
    public FeedbackResult unmark(long accountId, long articleId, Topic topic) {
        return change(accountId, topic, profileId -> store.deleteFeedback(profileId, articleId));
    }

    /** The mark and the new weights are saved in one transaction: both or neither. */
    private FeedbackResult change(long accountId, Topic topic, LongConsumer changeFeedback) {
        long profileId = profiles.require(accountId).getId();
        store.lockProfile(profileId);
        int before = store.weights(profileId).getOrDefault(topic.getCode(), 0);

        changeFeedback.accept(profileId);
        Map<String, Integer> weights = store.marksByTopic(profileId).stream()
                .collect(Collectors.toMap(TopicMarks::topicCode,
                        marks -> Scoring.topicWeight(marks.likes(), marks.dislikes())));
        store.replaceWeights(profileId, weights, clock.instant());

        return new FeedbackResult(toResponse(topic), before, weights.getOrDefault(topic.getCode(), 0));
    }

    @Transactional(readOnly = true)
    public Overview overview(long accountId) {
        Profile profile = profiles.require(accountId);
        Map<String, Integer> weights = store.weights(profile.getId());
        Map<String, TopicMarks> marks = store.marksByTopic(profile.getId()).stream()
                .collect(Collectors.toMap(TopicMarks::topicCode, Function.identity()));

        Set<String> interestCodes = codes(profile.getInterests());
        List<Topic> all = topics.findAllByOrderByPositionAsc();
        List<TopicResponse> interests = all.stream()
                .filter(topic -> interestCodes.contains(topic.getCode()))
                .map(PersonalizationService::toResponse)
                .toList();
        List<LearnedTopic> learned = all.stream()
                .filter(topic -> marks.containsKey(topic.getCode()))
                .map(topic -> new LearnedTopic(toResponse(topic), weights.getOrDefault(topic.getCode(), 0),
                        marks.get(topic.getCode()).likes(), marks.get(topic.getCode()).dislikes()))
                .toList();
        return new Overview(interests, learned,
                learned.stream().mapToInt(LearnedTopic::likes).sum(),
                learned.stream().mapToInt(LearnedTopic::dislikes).sum());
    }

    /** Forgets marks and weights. Interests, the profile and the news stay. */
    @Transactional
    public void reset(long accountId) {
        long profileId = profiles.require(accountId).getId();
        store.lockProfile(profileId);
        store.deleteAll(profileId);
    }

    private static Set<String> codes(Set<Topic> topics) {
        return topics.stream().map(Topic::getCode).collect(Collectors.toSet());
    }

    private static TopicResponse toResponse(Topic topic) {
        return new TopicResponse(topic.getCode(), topic.getName());
    }
}
