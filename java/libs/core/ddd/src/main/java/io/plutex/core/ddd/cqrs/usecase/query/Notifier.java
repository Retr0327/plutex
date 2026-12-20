package io.plutex.core.ddd.cqrs.usecase.query;

import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;
import io.plutex.core.ddd.usecase.port.in.interactor.Reactor;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCase;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;

/**
 * {@code Notifier} is responsible for upholding the cross-layer principle of Clean Architecture
 * when propagating internal domain events outward, meaning that objects from the entities layer
 * must not leave the use cases layer and travel directly outward.
 *
 * <p>{@code Notifier} and {@link io.plutex.core.ddd.usecase.port.in.interactor.Reactor Reactor} are
 * siblings. Each one directly extends {@link UseCase}. Neither is derived from the other. They
 * share the same shape—an {@link Input} in (carrying a {@link DomainEventData}) and a {@link
 * DefaultOutput} out—but differ in intent. A {@code Reactor} applies business rules, whereas a
 * {@code Notifier} publishes events outward.
 *
 * @param <I> the type parameter for representing a use case input
 * @see Reactor
 */
@SuppressWarnings("rawtypes")
public interface Notifier<I extends Input> extends UseCase<I, DefaultOutput> {
  /**
   * A ready-made {@link Input} that carries the internal domain event to be converted and published
   * outward.
   */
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
