package io.github.rustijan.personalcalendar.news;

import java.time.Duration;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** How the latest loading of a source went. */
@Entity
@Table(name = "news_source_status")
public class NewsSourceStatus {

    @Id
    private String source;

    @Column(name = "last_success_at")
    private Instant lastSuccessAt;

    @Column(name = "last_error_at")
    private Instant lastErrorAt;

    /** Null when the latest attempt succeeded. */
    @Column(name = "last_error")
    private String lastError;

    protected NewsSourceStatus() {
    }

    public NewsSourceStatus(String source) {
        this.source = source;
    }

    void succeeded(Instant now) {
        lastSuccessAt = now;
        lastError = null;
    }

    /** Keeps lastSuccessAt: the interface shows how old the saved news is. */
    void failed(Instant now, String message) {
        lastErrorAt = now;
        lastError = message;
    }

    public boolean isFailing() {
        return lastError != null;
    }

    /** Good news stays fresh for refreshAfter; a failure is retried after retryAfter. */
    boolean isDue(Instant now, Duration refreshAfter, Duration retryAfter) {
        if (isFailing()) {
            return !now.isBefore(lastErrorAt.plus(retryAfter));
        }
        return lastSuccessAt == null || !now.isBefore(lastSuccessAt.plus(refreshAfter));
    }

    public String getSource() {
        return source;
    }

    public Instant getLastSuccessAt() {
        return lastSuccessAt;
    }

    public Instant getLastErrorAt() {
        return lastErrorAt;
    }

    public String getLastError() {
        return lastError;
    }
}
