package io.plutex.core.ddd.model;

import java.util.List;
import java.util.Optional;

/**
 * {@code DomainEventSource} is an interface to represent a capability of applying and storing
 * domain events.
 *
 * @param <E> the type parameter for domain event
 */
public interface DomainEventSource<E extends InternalDomainEvent> {
  void apply(E event);

  void clearDomainEvents();

  List<E> getDomainEvents();

  Optional<E> getLastDomainEvent();

  int getDomainEventSize();
}
