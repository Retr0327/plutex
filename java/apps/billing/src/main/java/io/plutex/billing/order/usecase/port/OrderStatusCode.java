package io.plutex.billing.order.usecase.port;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

public enum OrderStatusCode {
  PENDING(1),
  PAID(2),
  CANCELLED(3);

  private final Integer value;

  OrderStatusCode(Integer value) {
    this.value = value;
  }

  @JsonValue
  public Integer getValue() {
    return this.value;
  }

  @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
  public static OrderStatusCode fromJson(Integer value) {
    if (Objects.isNull(value)) {
      return null;
    }
    return fromValue(value)
        .orElseThrow(() -> new IllegalArgumentException("Invalid OrderStatusCode value: " + value));
  }

  public static Optional<OrderStatusCode> fromValue(Integer value) {
    return Arrays.stream(values()).filter(status -> status.value.equals(value)).findFirst();
  }

  public static boolean isValid(Integer value) {
    return fromValue(value).isPresent();
  }

  @Override
  public String toString() {
    return this.value.toString();
  }
}
