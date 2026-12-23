package io.plutex.billing.order.adapter.in.rest;

import io.plutex.billing.order.adapter.in.rest.CreateOrderController.CreateOrderResponse;
import io.plutex.billing.order.usecase.port.OrderDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public final class CreateOrderPresenter {
  private CreateOrderPresenter() {}

  public static CreateOrderResponse present(OrderDto orderDto) {
    List<CreateOrderResponse.OrderItemResponse> items =
        Objects.isNull(orderDto.items())
            ? new ArrayList<>()
            : orderDto.items().stream()
                .map(
                    item ->
                        new CreateOrderResponse.OrderItemResponse(
                            item.id(),
                            item.productName(),
                            item.quantity(),
                            item.unitPrice(),
                            item.updatedAt(),
                            item.createdAt()))
                .collect(Collectors.toList());

    return new CreateOrderResponse(
        orderDto.id(),
        orderDto.customerName(),
        orderDto.status().getValue(),
        orderDto.updatedAt(),
        orderDto.createdAt(),
        items);
  }
}
