package br.com.polyanalyzer.infrastructure.adapter.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox")
public class OutboxEvent {

    public static enum EventType {
        FEEDBACK_RECEIVED,
        SENTIMENTS_ANALYZED,
        SENTIMENTS_ANALYZED_AND_TOPICS_CLASSIFIED,
    }

    public static OutboxEvent of(EventType eventType, String payload) {
        OutboxEvent event = new OutboxEvent();
        event.eventType = eventType;
        event.payload = payload;
        return event;
    }

    @Id
    public UUID id = UUID.randomUUID();
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;
    @Lob
    @NotNull
    @NotEmpty
    @Column(name = "payload", nullable = false, columnDefinition = "LONGTEXT")
    private String payload;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt = Instant.now();
    @Column(name = "published_at")
    private Instant publishedAt;

    protected OutboxEvent() {
    }

    public UUID id() {
        return id;
    }

    public EventType eventType() {
        return eventType;
    }

    public OutboxEvent markAsPublished() {
        if (this.publishedAt == null) {
            this.publishedAt = Instant.now();
        }
        return this;
    }

    public String payload() {
        return payload;
    }

}