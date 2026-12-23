package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.ValueObject;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record CreatedAt(Instant value) implements ValueObject {
  public CreatedAt {
    Objects.requireNonNull(value, "createdAt");
  }

  public static CreatedAt valueOf(Instant value) {
    return new CreatedAt(value);
  }

  public static CreatedAt valueOf(long epochMilli) {
    return valueOf(Instant.ofEpochMilli(epochMilli));
  }

  public boolean isOver10Minutes(Instant now) {
    return now.isAfter(value.plus(Duration.ofMinutes(10)));
  }
}
