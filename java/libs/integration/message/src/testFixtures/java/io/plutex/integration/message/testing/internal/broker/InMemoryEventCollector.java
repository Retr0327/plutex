package io.plutex.integration.message.testing.internal.broker;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import io.plutex.integration.message.testing.api.broker.TestEventCollector;
import java.util.ArrayList;
import java.util.List;

final class InMemoryEventCollector implements TestEventCollector {
  private final List<Message> messages = new ArrayList<>();

  void record(Message message) {
    messages.add(message);
  }

  @Override
  public List<DomainEventData> events(Kind kind) {
    return messages.stream().filter(m -> m.kind() == kind).map(Message::copyData).toList();
  }

  void clear() {
    messages.clear();
  }
}
