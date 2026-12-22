package io.plutex.core.ddd.usecase.port.inout.messaging;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;

/**
 * {@code DomainEventDataPublisher} is an interface for publishing and redelivering domain events
 * serialized as {@link DomainEventData}.
 */
public interface DomainEventDataPublisher {
  /**
   * Publishes an internal domain event to all matching subscribers.
   *
   * @param domainEventData the serialized internal domain event to be published
   */
  void publishInternal(DomainEventData domainEventData) throws PostEventFailureException;

  /**
   * Redelivers an internal or external domain event only to its original consumer.
   *
   * @param consumer the stable identifier of the consumer that originally received the event
   * @param domainEventData the serialized domain event to be redelivered
   */
  void redeliverTo(String consumer, DomainEventData domainEventData)
      throws PostEventFailureException;
}
