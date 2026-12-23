package io.github.rustijan.personalcalendar.news;

import java.time.Instant;

import io.github.rustijan.personalcalendar.topic.Topic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** A saved article. Read-only in Java: NewsStore writes the rows with SQL. */
@Entity
@Table(name = "news_article")
public class NewsArticle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String source;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_code")
    private Topic topic;

    /** The source's own category; phase 5 uses it for the age rule. */
    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private String url;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    protected NewsArticle() {
    }

    public Long getId() {
        return id;
    }

    public String getSource() {
        return source;
    }

    public Topic getTopic() {
        return topic;
    }

    public String getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getUrl() {
        return url;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
