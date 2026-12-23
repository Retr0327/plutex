package io.plutex.billing.invoice.entity;

import io.plutex.core.ddd.model.ValueObject;
import java.util.Objects;
import java.util.UUID;

public record InvoiceNumber(String value) implements ValueObject {
  private static final int MAX_LENGTH = 50;

  public InvoiceNumber {
    Objects.requireNonNull(value, "invoiceNumber");
    if (value.isBlank()) {
      throw new IllegalArgumentException("Invoice number cannot be blank");
    }
    value = value.strip();
    if (value.length() > MAX_LENGTH) {
      throw new IllegalArgumentException(
          "Invoice number cannot exceed " + MAX_LENGTH + " characters");
    }
  }

  public static InvoiceNumber valueOf(String value) {
    return new InvoiceNumber(value);
  }

  public static InvoiceNumber valueOf(UUID value) {
    return new InvoiceNumber(value.toString());
  }

  @Override
  public String toString() {
    return value;
  }
}
