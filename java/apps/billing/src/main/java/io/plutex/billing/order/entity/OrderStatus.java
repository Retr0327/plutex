package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.ValueObject;

public enum OrderStatus implements ValueObject {
  PENDING(1),
  PAID(2),
  CANCELLED(3);

  private final int value;

  OrderStatus(int value) {
    this.value = value;
  }

  public int value() {
    return value;
  }

  public static OrderStatus valueOf(int value) {
    for (OrderStatus status : values()) {
      if (status.value == value) {
        return status;
      }
    }
    throw new IllegalArgumentException("Invalid order status code: " + value);
  }
}
