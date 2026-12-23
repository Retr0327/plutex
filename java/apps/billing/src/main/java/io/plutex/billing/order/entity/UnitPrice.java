package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.ValueObject;
import java.util.Objects;

public record UnitPrice(Long value) implements ValueObject {

  public UnitPrice {
    Objects.requireNonNull(value, "unitPrice");
    if (value < 0) {
      throw new IllegalArgumentException("Unit price cannot be negative");
    }
  }

  public static UnitPrice valueOf(Long value) {
    return new UnitPrice(value);
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
