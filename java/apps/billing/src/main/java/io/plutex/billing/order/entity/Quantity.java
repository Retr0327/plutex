package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.ValueObject;
import java.util.Objects;

public record Quantity(Integer value) implements ValueObject {
  public Quantity {
    Objects.requireNonNull(value, "quantity");
    if (value <= 0) {
      throw new IllegalArgumentException("Quantity must be a positive integer");
    }
  }

  public static Quantity valueOf(Integer value) {
    return new Quantity(value);
  }

  public Quantity plus(Integer additional) {
    if (Objects.isNull(additional) || additional <= 0) {
      throw new IllegalArgumentException("Quantity increment must be a positive integer");
    }
    try {
      return valueOf(Math.addExact(value, additional));
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException("Quantity exceeds the maximum allowed value", e);
    }
  }

  @Override
  public String toString() {
    return String.valueOf(value);
  }
}
