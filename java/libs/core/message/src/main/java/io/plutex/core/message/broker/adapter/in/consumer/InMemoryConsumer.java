package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import java.util.List;
import java.util.Objects;

public final class InMemoryConsumer<Message> {
  private final InMemoryMessageBroker<Message> messageBroker;

  public InMemoryConsumer(InMemoryMessageBroker<Message> messageBroker) {
    this.messageBroker = Objects.requireNonNull(messageBroker);
  }

  public List<Message> poll(int from, int limit) {
    return messageBroker.poll(from, limit);
  }

  public int size() {
    return messageBroker.size();
  }
}
