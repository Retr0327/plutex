package io.plutex.core.ddd.usecase.port.in.interactor;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;

/**
 * {@code Reactor} is an in-port {@link UseCase} taking care of specific business rules whenever it
 * receives a message. It triggers a side effect (e.g., updating another aggregate or starting a
 * follow-up workflow) according to the message it received. Implementations must ensure idempotent
 * handling of messages so that processing the same message more than once has the same business
 * effect as processing it once.
 *
 * <p>{@code Reactor} and {@link io.plutex.core.ddd.cqrs.usecase.query.Notifier Notifier} are
 * siblings. Each one extends {@link UseCase} directly, and neither is derived from the other. Both
 * share the same shape (an {@link Input} carrying a {@link DomainEventData} in, a {@link
 * DefaultOutput} out) but differ in intent. A {@link io.plutex.core.ddd.cqrs.usecase.query.Notifier
 * Notifier} publishes events outward, whereas a {@code Reactor} applies business rules.
 * Implementations that need no dedicated input type may use the nested {@link DefaultInput} or the
 * shared {@link DomainEventDataInput}.
 *
 * @param <I> the type parameter for representing a use case input
 * @see UseCase
 * @see DomainEventDataInput
 */
@SuppressWarnings("rawtypes")
public interface Reactor<I extends Input> extends UseCase<I, DefaultOutput> {
  /** A ready-made {@link Input} that carries the internal domain event the reactor reacts to. */
  class DefaultInput implements Input {
    public DomainEventData event;

    public DomainEventData getEvent() {
      return event;
    }

    public DefaultInput setEvent(DomainEventData event) {
      this.event = event;
      return this;
    }

    public static DefaultInput create() {
      return new DefaultInput();
    }
  }
}
