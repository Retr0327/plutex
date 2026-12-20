package io.plutex.core.ddd.model;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/**
 * {@code AggregateRoot} is an abstract class for representing an aggregate root in DDD. All
 * concrete aggregate roots must be descendants of this class.
 *
 * @param <ID> the type parameter for aggregate root id
 * @param <E> the type parameter for domain event
 */
public abstract class AggregateRoot<ID, E extends InternalDomainEvent>
    implements Entity<ID>, DomainEventSource<E> {
  /** Events raised by this aggregate and pending its next repository write. */
  private final List<E> domainEvents;

  public static final long NO_VERSION = -1L;
  private final AtomicLong version;
  protected boolean isDeleted;

  protected AggregateRoot() {
    super();
    domainEvents = new CopyOnWriteArrayList<>();
    version = new AtomicLong(NO_VERSION);
    isDeleted = false;
  }

  public boolean isDeleted() {
    return isDeleted;
  }

  public long getVersion() {
    return version.get();
  }

  @Override
  public List<E> getDomainEvents() {
    return Collections.unmodifiableList(domainEvents);
  }

  @Override
  public Optional<E> getLastDomainEvent() {
    if (domainEvents.isEmpty()) {
      return Optional.empty();
    }
    return Optional.of(domainEvents.get(domainEvents.size() - 1));
  }

  @Override
  public int getDomainEventSize() {
    return domainEvents.size();
  }

  public void setVersion(long version) {
    this.version.set(version);
  }

  protected final void addDomainEvent(E event) {
    if (Objects.isNull(event)) {
      throw new IllegalArgumentException("Domain event cannot be null");
    }

    domainEvents.add(event);
  }

  @Override
  public void apply(E event) {
    if (Objects.isNull(event)) {
      throw new IllegalArgumentException("Event cannot be null");
    }
    addDomainEvent(event);
  }

  @Override
  public void clearDomainEvents() {
    domainEvents.clear();
  }
}
