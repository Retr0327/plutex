package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.EntityId;
import java.util.Objects;
import java.util.UUID;

public record OrderId(String value) implements EntityId<String> {
  public OrderId {
    Objects.requireNonNull(value, "orderId");
  }

  public static OrderId create() {
    return new OrderId(UUID.randomUUID().toString());
  }

  public static OrderId valueOf(String value) {
    return new OrderId(value);
  }

  public static OrderId valueOf(UUID value) {
    return new OrderId(value.toString());
  }

  @Override
  public String toString() {
    return value;
  }
}
