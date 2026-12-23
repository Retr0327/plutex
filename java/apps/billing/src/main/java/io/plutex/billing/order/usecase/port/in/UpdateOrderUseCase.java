package io.plutex.billing.order.usecase.port.in;

import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.core.ddd.cqrs.usecase.command.Command;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;

public interface UpdateOrderUseCase
    extends Command<UpdateOrderUseCase.UpdateOrderInput, UpdateOrderUseCase.UpdateOrderOutput> {
  class UpdateOrderInput implements Input {
    private String orderId;
    private OrderStatusCode status;

    public String getOrderId() {
      return orderId;
    }

    public OrderStatusCode getStatus() {
      return status;
    }

    public UpdateOrderInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }

    public UpdateOrderInput setStatus(OrderStatusCode status) {
      this.status = status;
      return this;
    }
  }

  class UpdateOrderOutput extends DefaultOutput<UpdateOrderOutput, OrderUseCaseErrorCode> {
    public static UpdateOrderOutput create() {
      return new UpdateOrderOutput();
    }
  }
}
