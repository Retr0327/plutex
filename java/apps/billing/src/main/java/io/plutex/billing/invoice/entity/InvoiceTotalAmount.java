package io.plutex.billing.invoice.entity;

import io.plutex.core.ddd.model.ValueObject;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record InvoiceTotalAmount(BigDecimal value) implements ValueObject {
  public static final int SCALE = 2;
  public static final int PRECISION = 10;

  public InvoiceTotalAmount {
    Objects.requireNonNull(value, "totalAmount");
    if (value.signum() < 0) {
      throw new IllegalArgumentException("Invoice total amount cannot be negative");
    }
    if (value.stripTrailingZeros().scale() > SCALE) {
      throw new IllegalArgumentException(
          "Invoice total amount cannot have more than " + SCALE + " decimal places");
    }

    value = value.setScale(SCALE, RoundingMode.UNNECESSARY);
    if (value.precision() > PRECISION) {
      throw new IllegalArgumentException(
          "Invoice total amount cannot exceed " + PRECISION + " digits");
    }
  }

  public static InvoiceTotalAmount valueOf(BigDecimal value) {
    return new InvoiceTotalAmount(value);
  }

  @Override
  public String toString() {
    return value.toPlainString();
  }
}
