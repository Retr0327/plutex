package io.plutex.core.message.broker.io.messagebroker;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class InMemoryMessageBroker<Message> {
  private final List<Message> messages = new ArrayList<>();

  public synchronized void post(Message message) {
    messages.add(Objects.requireNonNull(message));
  }

  public synchronized List<Message> poll(int from, int limit) {
    if (from < 0 || limit < 0) {
      throw new IllegalArgumentException("Negative offset or limit");
    }
    int count = Math.min(limit, messages.size() - from);
    if (count <= 0) {
      return List.of();
    }
    if (count == 1) {
      return List.of(messages.get(from));
    }
    return List.copyOf(messages.subList(from, from + count));
  }

  public synchronized int size() {
    return messages.size();
  }

  public synchronized void clear() {
    messages.clear();
  }
}
