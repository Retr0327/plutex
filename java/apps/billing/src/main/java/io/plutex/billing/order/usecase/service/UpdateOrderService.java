package io.plutex.billing.order.usecase.service;

import io.plutex.billing.order.entity.IsOrderUpdatableSpecification;
import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import java.util.Objects;
import java.util.Optional;

public class UpdateOrderService implements UpdateOrderUseCase {
  private final Repository<Order, OrderId> orderRepository;

  public UpdateOrderService(Repository<Order, OrderId> orderRepository) {
    this.orderRepository = Objects.requireNonNull(orderRepository);
  }

  @Override
  public UpdateOrderOutput execute(UpdateOrderInput input) throws UseCaseFailureException {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("orderId", input.getOrderId());
    Contract.requireNotNull("status", input.getStatus());

    UpdateOrderOutput output = UpdateOrderOutput.create();
    OrderId id = OrderId.valueOf(input.getOrderId());

    try {
      Optional<Order> orderResult = orderRepository.findById(id);
      if (orderResult.isEmpty()) {
        return output.fail().setErrorCode(OrderUseCaseErrorCode.ORDER_NOT_FOUND);
      }

      Order order = orderResult.get();
      IsOrderUpdatableSpecification spec = new IsOrderUpdatableSpecification();
      if (!spec.isSatisfiedBy(order)) {
        return output.reject().setErrorCode(OrderUseCaseErrorCode.ORDER_NOT_UPDATABLE);
      }

      if (input.getStatus() == OrderStatusCode.PAID && !order.isPaid()) {
        order.paid();
        orderRepository.save(order);
      }

      return output.setId(order.getId().value().toString()).succeed();
    } catch (RuntimeException e) {
      throw new UseCaseFailureException(e);
    }
  }
}
