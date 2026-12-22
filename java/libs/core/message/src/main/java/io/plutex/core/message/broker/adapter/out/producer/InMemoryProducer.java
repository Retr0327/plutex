package io.plutex.core.message.broker.adapter.out.producer;

import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import java.util.Objects;

public final class InMemoryProducer<Message> {
  private final InMemoryMessageBroker<Message> messageBroker;

  public InMemoryProducer(InMemoryMessageBroker<Message> messageBroker) {
    this.messageBroker = Objects.requireNonNull(messageBroker);
  }

  public void send(Message message) {
    messageBroker.post(message);
  }
}
