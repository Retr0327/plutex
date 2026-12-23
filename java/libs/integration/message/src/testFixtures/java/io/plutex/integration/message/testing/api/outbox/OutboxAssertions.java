package io.plutex.integration.message.testing.api.outbox;

import io.plutex.core.ddd.model.InternalDomainEvent;
import java.util.UUID;

/**
 * {@code OutboxAssertions} is an interface for asserting that an {@link InternalDomainEvent} is
 * pending in the outbox or has been marked as published.
 */
public interface OutboxAssertions {
  /** Returns the only pending outbox event matching the given event type and aggregate ID. */
  <T extends InternalDomainEvent> T assertPending(Class<T> type, String aggregateId);

  /** Asserts that the outbox event with the given ID is marked as published. */
  void assertPublished(UUID eventId);
}
