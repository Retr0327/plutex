package io.plutex.core.message.broker.adapter.out.publisher;

import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.core.message.broker.adapter.out.producer.MessageProducer;
import java.util.Objects;

public class GenericExternalDomainEventPublisher<R, E extends ExternalDomainEvent>
    implements ExternalDomainEventPublisher<E> {
  private final MessageProducer<R> messageProducer;
  private final ExternalEventEnvelopeFactory<R, E> envelopeFactory;

  public GenericExternalDomainEventPublisher(
      MessageProducer<R> messageProducer, ExternalEventEnvelopeFactory<R, E> envelopeFactory) {
    this.messageProducer = Objects.requireNonNull(messageProducer);
    this.envelopeFactory = Objects.requireNonNull(envelopeFactory);
  }

  @Override
  public void publish(E event) {
    messageProducer.post(envelopeFactory.create(event));
  }
}
