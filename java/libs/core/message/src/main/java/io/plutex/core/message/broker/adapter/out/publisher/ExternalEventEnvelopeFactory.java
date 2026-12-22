package io.plutex.core.message.broker.adapter.out.publisher;

import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;

@FunctionalInterface
public interface ExternalEventEnvelopeFactory<R, E extends ExternalDomainEvent> {
  R create(E event);
}
