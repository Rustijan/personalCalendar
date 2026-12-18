package io.github.rustijan.personalcalendar.profile;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import io.github.rustijan.personalcalendar.topic.Topic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

/**
 * Personal data of one account. Age and zodiac sign are not stored:
 * they are calculated from birthDate whenever needed (spec, F1).
 */
@Entity
@Table(name = "profile")
public class Profile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The owning account. Stored as a plain id: the profile never needs the password hash. */
    @Column(name = "user_id", nullable = false, unique = true, updatable = false)
    private Long accountId;

    @Column(nullable = false)
    private String name;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(name = "time_zone", nullable = false)
    private String timeZone;

    /** Rows of profile_interest. Hibernate inserts and deletes them when the set changes. */
    @ManyToMany
    @JoinTable(
            name = "profile_interest",
            joinColumns = @JoinColumn(name = "profile_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_code"))
    private Set<Topic> interests = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Profile() {
    }

    public Profile(Long accountId, Instant now) {
        this.accountId = accountId;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void update(String name, LocalDate birthDate, String timeZone, Set<Topic> interests, Instant now) {
        this.name = name;
        this.birthDate = birthDate;
        this.timeZone = timeZone;
        this.interests.clear();
        this.interests.addAll(interests);
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getName() {
        return name;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public Set<Topic> getInterests() {
        return interests;
    }
}
