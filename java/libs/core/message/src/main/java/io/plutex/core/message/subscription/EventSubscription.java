package io.plutex.core.message.subscription;

import java.util.Objects;
import java.util.Set;

/**
 * {@code EventSubscription} declares which domain event types a consumer subscribes to.
 *
 * @param consumer the stable subscriber identifier used for deduplication and redelivery
 * @param kind whether the subscription is for internal or external domain events
 * @param eventTypes the event type identifiers accepted by the subscriber
 */
public record EventSubscription(String consumer, Kind kind, Set<String> eventTypes) {
  public EventSubscription {
    Objects.requireNonNull(consumer);
    Objects.requireNonNull(kind);
    eventTypes = Set.copyOf(Objects.requireNonNull(eventTypes));
  }

  public enum Kind {
    INTERNAL,
    EXTERNAL
  }

  public static EventSubscription internal(String consumer, Set<String> eventTypes) {
    return new EventSubscription(consumer, Kind.INTERNAL, eventTypes);
  }

  public static EventSubscription external(String consumer, Set<String> eventTypes) {
    return new EventSubscription(consumer, Kind.EXTERNAL, eventTypes);
  }
}
