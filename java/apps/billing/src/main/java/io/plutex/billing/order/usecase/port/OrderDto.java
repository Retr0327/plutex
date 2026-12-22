package io.plutex.billing.order.usecase.port;

import io.plutex.billing.order.usecase.port.out.OrderData;
import io.plutex.billing.order.usecase.port.out.OrderItemData;
import java.util.List;
import java.util.Objects;

public record OrderDto(
    String id,
    String customerName,
    OrderStatusCode status,
    long version,
    Long updatedAt,
    Long createdAt,
    List<Item> items) {
  public static OrderDto from(OrderData orderData) {
    List<OrderItemData> itemEntities = orderData.getItems();
    List<Item> items =
        Objects.isNull(itemEntities)
            ? List.of()
            : itemEntities.stream()
                .map(
                    item ->
                        new Item(
                            item.getId(),
                            item.getProductName(),
                            item.getQuantity(),
                            item.getUnitPrice(),
                            item.getUpdatedAt(),
                            item.getCreatedAt()))
                .toList();

    OrderStatusCode statusCode =
        OrderStatusCode.fromValue(orderData.getStatus())
            .orElseThrow(
                () -> new IllegalStateException("Unknown order status: " + orderData.getStatus()));
    return new OrderDto(
        orderData.getId(),
        orderData.getCustomerName(),
        statusCode,
        orderData.getVersion(),
        orderData.getUpdatedAt(),
        orderData.getCreatedAt(),
        items);
  }

  public record Item(
      Long id,
      String productName,
      Integer quantity,
      Long unitPrice,
      Long updatedAt,
      Long createdAt) {}
}
