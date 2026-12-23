package io.plutex.billing.order.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.plutex.core.ddd.model.EntityId;
import java.util.Objects;

public record OrderItemId(Long value) implements EntityId<Long> {
  public OrderItemId {
    Objects.requireNonNull(value, "orderItemId");
    if (value < 0) {
      throw new IllegalArgumentException("OrderItemId cannot be negative");
    }
  }

  public static OrderItemId create() {
    return new OrderItemId(0L);
  }

  public static OrderItemId valueOf(Long value) {
    return new OrderItemId(value);
  }

  @JsonIgnore
  public boolean isPersisted() {
    return value > 0;
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
