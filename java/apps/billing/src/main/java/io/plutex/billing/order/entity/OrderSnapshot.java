package io.plutex.billing.order.entity;

import io.plutex.core.common.json.Json;
import java.util.List;

public record OrderSnapshot(
    String id,
    String customerName,
    String status,
    long createdAt,
    long updatedAt,
    List<Item> items) {
  public static final String PREVIOUS_SNAPSHOT = "previousSnapshot";
  public static final String SNAPSHOT = "snapshot";

  public record Item(String productName, int quantity, long unitPrice) {}

  public static OrderSnapshot from(Order order) {
    List<Item> items =
        order.getItems().getItems().stream()
            .map(
                item ->
                    new Item(
                        item.getProductName(),
                        item.getQuantity().value(),
                        item.getUnitPrice().value()))
            .toList();

    return new OrderSnapshot(
        order.getId().value(),
        order.getCustomerName(),
        order.getStatus().name(),
        order.getCreatedAt().value().toEpochMilli(),
        order.getUpdatedAt().toEpochMilli(),
        items);
  }

  public String toJson() {
    return Json.asString(this);
  }
}
