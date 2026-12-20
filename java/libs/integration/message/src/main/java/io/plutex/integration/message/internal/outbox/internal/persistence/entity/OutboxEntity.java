package io.plutex.integration.message.internal.outbox.internal.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "outbox")
public class OutboxEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 36)
  private String eventId;

  @Column(nullable = false, length = 36)
  private String aggregateId;

  @Column(nullable = false)
  private String eventType;

  @Column(columnDefinition = "json", nullable = false)
  private String payload;

  @Column(columnDefinition = "json", nullable = false)
  private String metadata;

  @Column(nullable = false)
  private String correlationId;

  @Column
  private Long publishedAt;

  @Column(nullable = false, updatable = false)
  private Long createdAt;

  public Long getId() {
    return id;
  }

  public String getEventId() {
    return eventId;
  }

  public String getAggregateId() {
    return aggregateId;
  }

  public String getEventType() {
    return eventType;
  }

  public String getPayload() {
    return payload;
  }

  public String getMetadata() {
    return metadata;
  }

  public String getCorrelationId() {
    return correlationId;
  }

  public Long getPublishedAt() {
    return publishedAt;
  }

  public Long getCreatedAt() {
    return createdAt;
  }

  public OutboxEntity setId(Long id) {
    this.id = id;
    return this;
  }

  public OutboxEntity setEventId(String eventId) {
    this.eventId = eventId;
    return this;
  }

  public OutboxEntity setAggregateId(String aggregateId) {
    this.aggregateId = aggregateId;
    return this;
  }

  public OutboxEntity setEventType(String eventType) {
    this.eventType = eventType;
    return this;
  }

  public OutboxEntity setPayload(String payload) {
    this.payload = payload;
    return this;
  }

  public OutboxEntity setMetadata(String metadata) {
    this.metadata = metadata;
    return this;
  }

  public OutboxEntity setCorrelationId(String correlationId) {
    this.correlationId = correlationId;
    return this;
  }

  public OutboxEntity setPublishedAt(Long publishedAt) {
    this.publishedAt = publishedAt;
    return this;
  }

  public OutboxEntity setCreatedAt(Long createdAt) {
    this.createdAt = createdAt;
    return this;
  }
}
