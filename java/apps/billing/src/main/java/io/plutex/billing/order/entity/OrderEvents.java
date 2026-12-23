package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.model.InternalDomainEvent;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public sealed interface OrderEvents extends InternalDomainEvent {
  String MAPPING_TYPE_PREFIX = "internal.billing.OrderEvents$";

  OrderId orderId();

  @Override
  default String source() {
    return orderId().value().toString();
  }

  record OrderCreated(
      OrderId orderId,
      TotalAmount totalAmount,
      UUID id,
      Instant occurredOn,
      Map<String, String> metadata)
      implements OrderEvents, InternalDomainEvent.ConstructionEvent {

    public OrderCreated {
      Objects.requireNonNull(orderId);
      Objects.requireNonNull(totalAmount);
      Objects.requireNonNull(id);
      Objects.requireNonNull(occurredOn);
      metadata = Map.copyOf(Objects.requireNonNull(metadata));
    }

    @Override
    public Map<String, String> metadata() {
      return metadata;
    }
  }

  record OrderPaid(OrderId orderId, UUID id, Instant occurredOn, Map<String, String> metadata)
      implements OrderEvents {
    public OrderPaid {
      Objects.requireNonNull(orderId);
      Objects.requireNonNull(id);
      Objects.requireNonNull(occurredOn);
      metadata = Map.copyOf(metadata);
    }

    @Override
    public Map<String, String> metadata() {
      return metadata;
    }
  }

  static DomainEventTypeMapper mapper() {
    DomainEventTypeMapper mapper = DomainEventTypeMapper.create();
    Set<Class<? extends OrderEvents>> eventClasses = Set.of(OrderCreated.class, OrderPaid.class);
    for (var eventClass : eventClasses) {
      mapper.put(MAPPING_TYPE_PREFIX + eventClass.getSimpleName(), eventClass);
    }
    return mapper;
  }
}
