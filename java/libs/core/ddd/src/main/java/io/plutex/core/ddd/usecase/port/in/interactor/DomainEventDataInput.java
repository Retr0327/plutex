package io.plutex.core.ddd.usecase.port.in.interactor;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;

/**
 * {@code DomainEventDataInput} is a ready-made {@link Input} carrying one {@link DomainEventData},
 * the serialized form of an internal domain event as it crosses the boundary into a use case.
 *
 * <p>Message-driven use cases each receive a domain event and nothing else. A {@link Reactor} that
 * applies business rules, a {@link io.plutex.core.ddd.cqrs.usecase.query.Notifier Notifier} that
 * publishes events outward, and a {@link UseCase} that projects a read model all take in the same
 * thing. This class gives them one shared input type instead of a nested {@code DefaultOutput}
 * repeated per in-port.
 *
 * <p>Use it either directly or as the superclass of an input that carries more than the event. Its
 * {@link #event} field holds data crossing a boundary, so it is a public field of a plain data
 * holder rather than an encapsulated attribute.
 */
public class DomainEventDataInput implements Input {
  /** The internal domain event, in its serialized form, to be handled. */
  public DomainEventData event;

  public DomainEventData getEvent() {
    return event;
  }

  public DomainEventDataInput setEvent(DomainEventData event) {
    this.event = event;
    return this;
  }

  /**
   * Creates an empty input; {@link #event} has to be set before the use case is executed.
   *
   * @return a new, empty {@code DomainEventDataInput}
   */
  public static DomainEventDataInput create() {
    return new DomainEventDataInput();
  }
}
