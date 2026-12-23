package io.plutex.billing.order.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.order.usecase.port.in.GetOrderUseCase;
import io.plutex.billing.order.usecase.port.in.GetOrderUseCase.GetOrderInput;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase.UpdateOrderInput;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@BillingUseCaseTest
@WithOrder
class GetOrderServiceTest {
  @Autowired
  private GetOrderUseCase getOrder;

  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private UpdateOrderUseCase updateOrder;

  @Test
  void execute_returnsOnlyTheRequestedOrderAndItsItems() {
    // Given Alice ordered tea and Bob ordered cake
    String orderId = givenOrder("Alice", "Tea", 2, 75);
    givenOrder("Bob", "Cake", 1, 40);

    // When Alice's order is retrieved by ID
    var output = getOrder.execute(new GetOrderInput().setOrderId(orderId));

    // Then the result shows Alice's pending order with tea as its only item
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isEqualTo(orderId);
    var dto = output.getDto();
    assertThat(dto.id()).isEqualTo(orderId);
    assertThat(dto.customerName()).isEqualTo("Alice");
    assertThat(dto.status()).isEqualTo(OrderStatusCode.PENDING);
    assertThat(dto.version()).isZero();
    assertThat(dto.updatedAt()).isEqualTo(dto.createdAt());
    assertThat(dto.items()).hasSize(1);
    var item = dto.items().getFirst();
    assertThat(item.id()).isPositive();
    assertThat(item.productName()).isEqualTo("Tea");
    assertThat(item.quantity()).isEqualTo(2);
    assertThat(item.unitPrice()).isEqualTo(75L);
    assertThat(item.createdAt()).isEqualTo(dto.createdAt());
    assertThat(item.updatedAt()).isEqualTo(item.createdAt());
  }

  @Test
  void execute_returnsTheLatestStatusAndVersionAfterPayment() {
    // Given Alice has paid for her order
    String orderId = givenOrder("Alice", "Tea", 2, 75);
    var paid =
        updateOrder.execute(
            new UpdateOrderInput().setOrderId(orderId).setStatus(OrderStatusCode.PAID));
    assertThat(paid.getExitCode()).isEqualTo(ExitCode.SUCCESS);

    // When the order is retrieved after payment
    var output = getOrder.execute(new GetOrderInput().setOrderId(orderId));

    // Then the result shows PAID at version 1
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getDto().status()).isEqualTo(OrderStatusCode.PAID);
    assertThat(output.getDto().version()).isOne();
  }

  @Test
  void execute_reportsAnUnknownOrderWithoutReturningAnotherOrder() {
    // Given Alice has an existing order
    givenOrder("Alice", "Tea", 2, 75);

    // When a different, unknown order ID is requested
    var output = getOrder.execute(new GetOrderInput().setOrderId("missing"));

    // Then the lookup returns ORDER_NOT_FOUND with no order details
    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(OrderUseCaseErrorCode.ORDER_NOT_FOUND);
    assertThat(output.getDto()).isNull();
  }

  private String givenOrder(String customerName, String productName, int quantity, long unitPrice) {
    var item =
        new OrderItemInput()
            .setProductName(productName)
            .setQuantity(quantity)
            .setUnitPrice(unitPrice);
    var input = new CreateOrderInput().setCustomerName(customerName).setItems(List.of(item));
    var output = createOrder.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return output.getId();
  }
}
