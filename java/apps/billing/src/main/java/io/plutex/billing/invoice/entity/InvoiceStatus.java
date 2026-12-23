package io.plutex.billing.invoice.entity;

import io.plutex.core.ddd.model.ValueObject;

public enum InvoiceStatus implements ValueObject {
  ISSUED(1),
  PAID(2),
  CANCELLED(3);

  private final int value;

  InvoiceStatus(int value) {
    this.value = value;
  }

  public int value() {
    return value;
  }

  public static InvoiceStatus valueOf(int value) {
    for (InvoiceStatus status : values()) {
      if (status.value == value) {
        return status;
      }
    }
    throw new IllegalArgumentException("Invalid invoice status code: " + value);
  }
}
