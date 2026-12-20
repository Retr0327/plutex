package io.plutex.core.ddd.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** {@code DomainEvent} is an interface for representing domain events in DDD. */
public interface DomainEvent extends ValueObject {
  UUID id();

  Instant occurredOn();

  String source();

  Map<String, String> metadata();
}
