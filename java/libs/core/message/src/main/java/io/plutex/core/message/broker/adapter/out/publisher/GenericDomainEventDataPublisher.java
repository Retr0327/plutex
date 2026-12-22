package io.plutex.core.message.broker.adapter.out.publisher;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.message.broker.adapter.out.producer.MessageProducer;
import java.util.Objects;
import java.util.function.BiConsumer;

public class GenericDomainEventDataPublisher implements DomainEventDataPublisher {
  private final MessageProducer<DomainEventData> messageProducer;
  private final BiConsumer<String, DomainEventData> redelivery;

  public GenericDomainEventDataPublisher(
      MessageProducer<DomainEventData> messageProducer,
      BiConsumer<String, DomainEventData> redelivery) {
    this.messageProducer = Objects.requireNonNull(messageProducer);
    this.redelivery = Objects.requireNonNull(redelivery);
  }

  @Override
  public void publishInternal(DomainEventData data) {
    messageProducer.post(data);
  }

  @Override
  public void redeliverTo(String consumer, DomainEventData data) {
    redelivery.accept(consumer, data);
  }
}
