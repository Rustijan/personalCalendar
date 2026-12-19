package io.github.rustijan.personalcalendar.profile;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.github.rustijan.personalcalendar.common.error.ApiException;
import io.github.rustijan.personalcalendar.topic.Topic;
import io.github.rustijan.personalcalendar.topic.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    static final String NO_PROFILE = "Профиль ещё не заполнен.";

    private final ProfileRepository profiles;
    private final TopicRepository topics;
    private final Clock clock;

    public ProfileService(ProfileRepository profiles, TopicRepository topics, Clock clock) {
        this.profiles = profiles;
        this.topics = topics;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(long accountId) {
        return toResponse(require(accountId));
    }

    /** The profile of the logged-in account, for other features such as habits. 404 if not filled in. */
    @Transactional(readOnly = true)
    public Profile require(long accountId) {
        return profiles.findByAccountId(accountId)
                .orElseThrow(() -> ApiException.notFound(NO_PROFILE));
    }

    /** Today's date where the user lives, not where the server runs. */
    public LocalDate today(Profile profile) {
        return LocalDate.now(clock.withZone(ZoneId.of(profile.getTimeZone())));
    }

    /** Creates the profile on first save, updates it afterwards (PUT semantics). */
    @Transactional
    public ProfileResponse save(long accountId, ProfileRequest request) {
        ZoneId zone = parseZone(request.timeZone());
        LocalDate today = LocalDate.now(clock.withZone(zone));
        BirthDateRules.validate(request.birthDate(), today)
                .ifPresent(message -> {
                    throw ApiException.invalidField("birthDate", message);
                });
        Set<Topic> interests = findTopics(request.interests());

        Instant now = Instant.now(clock);
        Profile profile = profiles.findByAccountId(accountId)
                .orElseGet(() -> new Profile(accountId, now));
        profile.update(request.name().trim(), request.birthDate(), zone.getId(), interests, now);
        return toResponse(profiles.save(profile));
    }

    private Set<Topic> findTopics(List<String> codes) {
        Set<String> unique = new HashSet<>(codes);
        List<Topic> found = topics.findAllById(unique);
        if (found.size() != unique.size()) {
            throw ApiException.invalidField("interests", "Выбрана неизвестная тема.");
        }
        return new HashSet<>(found);
    }

    private static ZoneId parseZone(String timeZone) {
        try {
            return ZoneId.of(timeZone);
        } catch (DateTimeException exception) {
            throw ApiException.invalidField("timeZone", "Неизвестный часовой пояс.");
        }
    }

    private ProfileResponse toResponse(Profile profile) {
        LocalDate today = today(profile);
        List<String> interestCodes = profile.getInterests().stream()
                .sorted(Comparator.comparingInt(Topic::getPosition))
                .map(Topic::getCode)
                .toList();
        return new ProfileResponse(
                profile.getName(),
                profile.getBirthDate(),
                BirthDateRules.ageOn(profile.getBirthDate(), today),
                ProfileResponse.Zodiac.of(ZodiacSign.of(profile.getBirthDate())),
                profile.getTimeZone(),
                interestCodes);
    }
}
