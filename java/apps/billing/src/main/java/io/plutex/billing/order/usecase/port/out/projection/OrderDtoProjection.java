package io.plutex.billing.order.usecase.port.out.projection;

import io.plutex.billing.order.usecase.port.OrderDto;
import io.plutex.core.ddd.cqrs.usecase.query.Projection;
import io.plutex.core.ddd.cqrs.usecase.query.ProjectionInput;
import java.util.List;
import java.util.Optional;

public interface OrderDtoProjection
    extends Projection<OrderDtoProjection.OrderDtoProjectionInput, Optional<OrderDto>> {

  List<OrderDto> queryByCustomerName(String customerName);

  class OrderDtoProjectionInput implements ProjectionInput {
    private String orderId;

    public String getOrderId() {
      return orderId;
    }

    public OrderDtoProjectionInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }
  }
}
