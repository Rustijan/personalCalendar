package io.github.rustijan.personalcalendar.topic;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** A news topic a user can follow, e.g. SPORT / «Спорт». Filled by migration V1. */
@Entity
@Table(name = "topic")
public class Topic {

    @Id
    private String code;

    @Column(nullable = false)
    private String name;

    /** Display order in the interface. */
    @Column(nullable = false)
    private short position;

    /** Required by JPA; topics are never created from Java. */
    protected Topic() {
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public short getPosition() {
        return position;
    }
}
