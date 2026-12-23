package io.plutex.billing.order.usecase.service;

import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.entity.OrderItem;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.order.usecase.port.out.inquiry.CheckOrderExistenceByOrderIdInquiry;
import io.plutex.billing.order.usecase.port.out.inquiry.CheckOrderExistenceByOrderIdInquiry.CheckOrderExistenceByOrderIdInquiryInput;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CreateOrderService implements CreateOrderUseCase {
  private final Repository<Order, OrderId> orderRepository;
  private final CheckOrderExistenceByOrderIdInquiry checkOrderExistenceByOrderIdInquiry;

  public CreateOrderService(
      Repository<Order, OrderId> orderRepository,
      CheckOrderExistenceByOrderIdInquiry checkOrderExistenceByOrderIdInquiry) {
    this.orderRepository = Objects.requireNonNull(orderRepository);
    this.checkOrderExistenceByOrderIdInquiry =
        Objects.requireNonNull(checkOrderExistenceByOrderIdInquiry);
  }

  @Override
  public CreateOrderOutput execute(CreateOrderInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("customerName", input.getCustomerName());
    Contract.requireNotNull("items", input.getItems());

    CreateOrderOutput output = CreateOrderOutput.create();
    try {
      List<OrderItem.CreateArgs> orderItemDtoList = new ArrayList<>();
      if (Objects.nonNull(input.getItems())) {
        for (var item : input.getItems()) {
          orderItemDtoList.add(
              Objects.isNull(item)
                  ? null
                  : new OrderItem.CreateArgs(
                      item.getProductName(), item.getQuantity(), item.getUnitPrice()));
        }
      }

      Order order = Order.create(new Order.CreateArgs(input.getCustomerName(), orderItemDtoList));
      String orderId = order.getId().toString();
      boolean orderExists =
          checkOrderExistenceByOrderIdInquiry.query(
              new CheckOrderExistenceByOrderIdInquiryInput().setOrderId(orderId));
      if (orderExists) {
        return output
            .setErrorCode(OrderUseCaseErrorCode.ORDER_CONFLICT)
            .setMessage("Order already exists [orderId=" + orderId + "]")
            .fail();
      }

      orderRepository.save(order);
      return output.setId(orderId).succeed();
    } catch (Exception e) {
      throw new UseCaseFailureException(e);
    }
  }
}
