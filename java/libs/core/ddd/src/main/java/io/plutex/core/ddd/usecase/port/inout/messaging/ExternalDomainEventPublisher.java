package io.plutex.core.ddd.usecase.port.inout.messaging;

import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;

/**
 * {@code ExternalDomainEventPublisher} is an interface for publishing {@link ExternalDomainEvent},
 * which must be delivered to other bounded contexts.
 */
public interface ExternalDomainEventPublisher<E extends ExternalDomainEvent> {
  void publish(E event) throws PostEventFailureException;
}
