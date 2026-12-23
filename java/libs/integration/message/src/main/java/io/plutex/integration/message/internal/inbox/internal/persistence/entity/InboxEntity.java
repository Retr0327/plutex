package io.plutex.integration.message.internal.inbox.internal.persistence.entity;

import io.plutex.integration.message.internal.inbox.internal.persistence.entity.converter.InboxStatusConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inbox")
public class InboxEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String consumer;

  @Column(nullable = false, length = 36)
  private String eventId;

  @Column(nullable = false)
  private String eventType;

  @Convert(converter = InboxStatusConverter.class)
  @Column(nullable = false)
  private InboxStatus status;

  @Column(columnDefinition = "json", nullable = false)
  private String payload;

  @Column(columnDefinition = "json", nullable = false)
  private String metadata;

  @Column(columnDefinition = "text")
  private String error;

  @Column(nullable = false)
  private Integer attemptCount;

  @Column
  private Long completedAt;

  @Column
  private Long nextRetryAt;

  @Column
  private Long quarantinedAt;

  @Column(nullable = false, updatable = false)
  private Long createdAt;

  public Long getId() {
    return id;
  }

  public String getConsumer() {
    return consumer;
  }

  public String getEventId() {
    return eventId;
  }

  public String getEventType() {
    return eventType;
  }

  public InboxStatus getStatus() {
    return status;
  }

  public String getPayload() {
    return payload;
  }

  public String getMetadata() {
    return metadata;
  }

  public String getError() {
    return error;
  }

  public Integer getAttemptCount() {
    return attemptCount;
  }

  public Long getCompletedAt() {
    return completedAt;
  }

  public Long getNextRetryAt() {
    return nextRetryAt;
  }

  public Long getQuarantinedAt() {
    return quarantinedAt;
  }

  public Long getCreatedAt() {
    return createdAt;
  }

  public InboxEntity setId(Long id) {
    this.id = id;
    return this;
  }

  public InboxEntity setConsumer(String consumer) {
    this.consumer = consumer;
    return this;
  }

  public InboxEntity setEventId(String eventId) {
    this.eventId = eventId;
    return this;
  }

  public InboxEntity setEventType(String eventType) {
    this.eventType = eventType;
    return this;
  }

  public InboxEntity setStatus(InboxStatus status) {
    this.status = status;
    return this;
  }

  public InboxEntity setPayload(String payload) {
    this.payload = payload;
    return this;
  }

  public InboxEntity setMetadata(String metadata) {
    this.metadata = metadata;
    return this;
  }

  public InboxEntity setError(String error) {
    this.error = error;
    return this;
  }

  public InboxEntity setAttemptCount(Integer attemptCount) {
    this.attemptCount = attemptCount;
    return this;
  }

  public InboxEntity setCompletedAt(Long completedAt) {
    this.completedAt = completedAt;
    return this;
  }

  public InboxEntity setNextRetryAt(Long nextRetryAt) {
    this.nextRetryAt = nextRetryAt;
    return this;
  }

  public InboxEntity setQuarantinedAt(Long quarantinedAt) {
    this.quarantinedAt = quarantinedAt;
    return this;
  }

  public InboxEntity setCreatedAt(Long createdAt) {
    this.createdAt = createdAt;
    return this;
  }
}
