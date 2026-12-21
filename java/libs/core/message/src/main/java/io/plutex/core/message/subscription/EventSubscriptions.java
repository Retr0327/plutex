package io.plutex.core.message.subscription;

import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;

/**
 * {@code EventSubscriptions} creates an {@link EventSubscription} from a consumer identifier and
 * domain event classes.
 *
 * <p>It resolves each class to its registered event type identifier using {@link DomainEventMapper}
 * for internal events or {@link ExternalDomainEventMapper} for external ones.
 */
public final class EventSubscriptions {
  private EventSubscriptions() {}

  public static EventSubscription internal(
      String consumer,
      DomainEventMapper domainEventMapper,
      Set<Class<? extends InternalDomainEvent>> eventClasses) {
    return EventSubscription.internal(
        consumer,
        EventSubscriptions.<InternalDomainEvent>resolveTypes(
            eventClasses, domainEventMapper::typeOf));
  }

  public static EventSubscription external(
      String consumer,
      ExternalDomainEventMapper externalDomainEventMapper,
      Set<Class<? extends ExternalDomainEvent>> eventClasses) {
    return EventSubscription.external(
        consumer,
        EventSubscriptions.<ExternalDomainEvent>resolveTypes(
            eventClasses, externalDomainEventMapper::typeOf));
  }

  private static <E> Set<String> resolveTypes(
      Set<Class<? extends E>> eventClasses, Function<Class<? extends E>, String> typeOf) {
    Set<String> eventTypes = new LinkedHashSet<>();
    for (Class<? extends E> eventClass : eventClasses) {
      eventTypes.add(typeOf.apply(eventClass));
    }
    return eventTypes;
  }
}
