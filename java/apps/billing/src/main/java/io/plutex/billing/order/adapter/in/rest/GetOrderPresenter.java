package io.plutex.billing.order.adapter.in.rest;

import io.plutex.billing.order.adapter.in.rest.GetOrderController.GetOrderResponse;
import io.plutex.billing.order.usecase.port.OrderDto;
import java.util.List;
import java.util.stream.Collectors;

public final class GetOrderPresenter {
  private GetOrderPresenter() {}

  public static GetOrderResponse present(OrderDto orderDto) {
    List<GetOrderResponse.OrderItemResponse> items =
        orderDto.items().stream()
            .map(
                item ->
                    new GetOrderResponse.OrderItemResponse(
                        item.id(),
                        item.productName(),
                        item.quantity(),
                        item.unitPrice(),
                        item.updatedAt(),
                        item.createdAt()))
            .collect(Collectors.toList());

    return new GetOrderResponse(
        orderDto.id(),
        orderDto.customerName(),
        orderDto.status().getValue(),
        orderDto.version(),
        orderDto.updatedAt(),
        orderDto.createdAt(),
        items);
  }
}
