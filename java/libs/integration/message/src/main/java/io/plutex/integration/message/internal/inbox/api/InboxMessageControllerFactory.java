package io.plutex.integration.message.internal.inbox.api;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.broker.adapter.in.consumer.Delivery;
import io.plutex.core.message.controller.adapter.in.MessageController;
import io.plutex.core.message.subscription.ConsumerRegistration;
import java.util.function.Consumer;

@FunctionalInterface
public interface InboxMessageControllerFactory {
  /**
   * Binds a delivery controller to one subscription. Registration failures are reported and
   * propagated to the broker. After acknowledgement the inbox handles retries.
   */
  MessageController<Delivery<DomainEventData>> create(
      ConsumerRegistration registration, Consumer<RuntimeException> onFailure);
}
