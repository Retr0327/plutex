package io.plutex.billing.order.usecase.service;

import io.plutex.billing.order.usecase.port.OrderDto;
import io.plutex.billing.order.usecase.port.in.GetOrderUseCase;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.order.usecase.port.out.projection.OrderDtoProjection;
import io.plutex.billing.order.usecase.port.out.projection.OrderDtoProjection.OrderDtoProjectionInput;
import io.plutex.core.dbc.Contract;
import java.util.Objects;
import java.util.Optional;

public class GetOrderService implements GetOrderUseCase {
  private final OrderDtoProjection orderDtoProjection;

  public GetOrderService(OrderDtoProjection orderDtoProjection) {
    this.orderDtoProjection = Objects.requireNonNull(orderDtoProjection);
  }

  @Override
  public GetOrderOutput execute(GetOrderInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("orderId", input.getOrderId());

    GetOrderOutput output = GetOrderOutput.create();
    OrderDtoProjectionInput getOrderProjectionInput = new OrderDtoProjectionInput();
    Optional<OrderDto> projectionResult =
        orderDtoProjection.query(getOrderProjectionInput.setOrderId(input.getOrderId()));
    if (projectionResult.isEmpty()) {
      return output.fail().setErrorCode(OrderUseCaseErrorCode.ORDER_NOT_FOUND);
    }
    return output.succeed().setId(input.getOrderId()).setOrder(projectionResult.get());
  }
}
