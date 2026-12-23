package io.plutex.billing.order.usecase.port.in;

import io.plutex.billing.order.usecase.port.OrderDto;
import io.plutex.core.ddd.cqrs.usecase.query.Query;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;

public interface GetOrderUseCase
    extends Query<GetOrderUseCase.GetOrderInput, GetOrderUseCase.GetOrderOutput> {
  class GetOrderInput implements Input {
    private String orderId;

    public String getOrderId() {
      return orderId;
    }

    public GetOrderInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }
  }

  class GetOrderOutput extends DefaultOutput<GetOrderOutput, OrderUseCaseErrorCode> {
    private OrderDto dto;

    public static GetOrderOutput create() {
      return new GetOrderOutput();
    }

    public OrderDto getDto() {
      return dto;
    }

    public GetOrderOutput setOrder(OrderDto dto) {
      this.dto = dto;
      return this;
    }
  }
}
