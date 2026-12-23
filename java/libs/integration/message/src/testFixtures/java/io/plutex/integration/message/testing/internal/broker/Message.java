package io.plutex.integration.message.testing.internal.broker;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.subscription.EventSubscription;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import java.util.Objects;

record Message(Kind kind, DomainEventData data, String targetConsumer) {
  Message {
    Objects.requireNonNull(kind);
    data = copy(data);
  }

  boolean matches(EventSubscription subscription) {
    return Objects.nonNull(targetConsumer)
        ? targetConsumer.equals(subscription.consumer())
        : kind == subscription.kind() && subscription.eventTypes().contains(data.eventType());
  }

  DomainEventData copyData() {
    return copy(data);
  }

  private static DomainEventData copy(DomainEventData data) {
    return new DomainEventData(
        data.id(),
        data.eventType(),
        data.contentType(),
        data.payload().clone(),
        data.metadata().clone());
  }
}
