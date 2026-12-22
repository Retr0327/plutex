package io.plutex.core.message.broker.adapter.out.producer;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import java.util.Objects;
import java.util.function.Function;

public final class InMemoryMessageProducer<Message, BrokerRecord>
    implements MessageProducer<Message> {
  private final InMemoryProducer<BrokerRecord> messageProducer;
  private final Function<Message, BrokerRecord> encode;

  private InMemoryMessageProducer(
      InMemoryProducer<BrokerRecord> messageProducer, Function<Message, BrokerRecord> encode) {
    this.messageProducer = Objects.requireNonNull(messageProducer);
    this.encode = Objects.requireNonNull(encode);
  }

  public static InMemoryMessageProducer<DomainEventData, DomainEventData> internal(
      InMemoryProducer<DomainEventData> producer) {
    return internal(producer, Function.identity());
  }

  public static <R> InMemoryMessageProducer<DomainEventData, R> internal(
      InMemoryProducer<R> producer, Function<DomainEventData, R> encode) {
    return new InMemoryMessageProducer<>(producer, encode);
  }

  public static <M, R> InMemoryMessageProducer<M, R> external(
      InMemoryProducer<R> producer, Function<M, R> encode) {
    return new InMemoryMessageProducer<>(producer, encode);
  }

  @Override
  public void post(Message message) {
    messageProducer.send(encode.apply(message));
  }

  @Override
  public void close() {}
}
