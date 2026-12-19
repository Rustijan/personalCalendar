package io.github.rustijan.personalcalendar.habit;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "habit")
public class Habit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "profile_id", nullable = false, updatable = false)
    private Long profileId;

    @Column(nullable = false)
    private String title;

    @Column(name = "start_date", nullable = false, updatable = false)
    private LocalDate startDate;

    /** First day the habit is no longer shown; null while it is active. */
    @Column(name = "archived_on")
    private LocalDate archivedOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Habit() {
    }

    public Habit(Long profileId, String title, LocalDate startDate, Instant createdAt) {
        this.profileId = profileId;
        this.title = title;
        this.startDate = startDate;
        this.createdAt = createdAt;
    }

    /** Shown from the start date up to, but not including, the archive day. */
    public boolean isActiveOn(LocalDate date) {
        return !date.isBefore(startDate) && (archivedOn == null || date.isBefore(archivedOn));
    }

    public void rename(String newTitle) {
        this.title = newTitle;
    }

    /** Archiving twice keeps the first date, so repeating the request changes nothing. */
    public void archive(LocalDate today) {
        if (archivedOn == null) {
            // "today" can be before the start only if the user changed time zone.
            archivedOn = today.isBefore(startDate) ? startDate : today;
        }
    }

    public boolean isArchived() {
        return archivedOn != null;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public LocalDate getStartDate() {
        return startDate;
    }
}
