package io.plutex.billing.invoice.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.plutex.core.ddd.model.EntityId;
import java.util.Objects;

public record InvoiceId(Long value) implements EntityId<Long> {
  public InvoiceId {
    Objects.requireNonNull(value, "invoiceId");
    if (value < 0) {
      throw new IllegalArgumentException("InvoiceId cannot be negative");
    }
  }

  public static InvoiceId create() {
    return new InvoiceId(0L);
  }

  public static InvoiceId valueOf(Long value) {
    return new InvoiceId(value);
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
