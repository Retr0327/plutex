package io.plutex.core.message.subscription;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * {@code ConsumerRegistration} pairs an {@link EventSubscription} with the {@link
 * MessageController} that handles matching domain events.
 *
 * @param subscription the consumer's subscription to internal or external domain events
 * @param messageController the controller that receives each event as {@link DomainEventData}
 */
public record ConsumerRegistration(
    EventSubscription subscription, MessageController<DomainEventData> messageController) {
  public ConsumerRegistration {
    Objects.requireNonNull(subscription);
    Objects.requireNonNull(messageController);
  }

  public static Map<String, ConsumerRegistration> index(
      Stream<ConsumerRegistration> registrations) {
    var routes = new LinkedHashMap<String, ConsumerRegistration>();
    registrations.forEachOrdered(
        registration -> {
          String consumer = registration.subscription().consumer();
          ConsumerRegistration existing = routes.putIfAbsent(consumer, registration);
          if (Objects.nonNull(existing)) {
            throw new IllegalArgumentException("Duplicate consumer " + consumer);
          }
        });
    return Collections.unmodifiableMap(routes);
  }
}
