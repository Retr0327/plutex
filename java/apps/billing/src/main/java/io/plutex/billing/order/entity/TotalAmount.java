package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.ValueObject;
import java.util.Collection;
import java.util.Objects;

public record TotalAmount(int value) implements ValueObject {
  public TotalAmount {
    if (value < 0) {
      throw new IllegalArgumentException("Total amount cannot be negative");
    }
  }

  public static TotalAmount valueOf(int value) {
    return new TotalAmount(value);
  }

  public static TotalAmount valueOf(Collection<OrderItem> orderItems) {
    Objects.requireNonNull(orderItems, "orderItems");

    try {
      long total = 0L;
      for (OrderItem orderItem : orderItems) {
        long unitPrice = orderItem.getUnitPrice().value();
        int quantity = orderItem.getQuantity().value();
        total = Math.addExact(total, Math.multiplyExact(unitPrice, quantity));
      }
      return new TotalAmount(Math.toIntExact(total));
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException("Total amount cannot exceed " + Integer.MAX_VALUE, e);
    }
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
