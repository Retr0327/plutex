package io.plutex.integration.message.testing.api.broker;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import java.util.List;

/**
 * Observes messages during {@link TestMessageBroker#drain()}, including messages without a matching
 * subscription. Use inbox assertions to verify processing by a particular consumer.
 */
public interface TestEventCollector {
  /** Returns a snapshot in publication order, including redeliveries, since the last reset. */
  List<DomainEventData> events(Kind kind);
}
