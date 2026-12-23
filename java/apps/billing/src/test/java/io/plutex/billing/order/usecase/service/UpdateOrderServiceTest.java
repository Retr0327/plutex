package io.plutex.billing.order.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.entity.OrderEvents.OrderPaid;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.entity.OrderSnapshot;
import io.plutex.billing.order.entity.OrderStatus;
import io.plutex.billing.order.usecase.port.OrderStatusCode;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase.UpdateOrderInput;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.model.AggregateRoot;
import io.plutex.core.ddd.model.DateProvider;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
class UpdateOrderServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");

  @Autowired
  private UpdateOrderUseCase updateOrder;

  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private Repository<Order, OrderId> orders;

  @Autowired
  private OutboxAssertions outbox;

  @Autowired
  private JdbcTemplate jdbc;

  @BeforeEach
  void fixCreationTime() {
    DateProvider.useFixedInstant(CREATED_AT);
  }

  @AfterEach
  void restoreClock() {
    DateProvider.useSystemTime();
  }

  @Test
  void execute_acceptsPaymentAtExactlyTenMinutesAndRecordsBothSnapshots() {
    // Given a pending order with a ten-minute payment window
    String orderId = givenOrder();
    var created = outbox.assertPending(OrderCreated.class, orderId);
    Instant paidAt = CREATED_AT.plusSeconds(600);
    DateProvider.useFixedInstant(paidAt);

    // When payment arrives exactly ten minutes after creation
    var output = updateOrder.execute(payment(orderId));

    // Then the order is paid and OrderPaid captures both versions of the order
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isEqualTo(orderId);
    var order = orders.findById(OrderId.valueOf(orderId)).orElseThrow();
    assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    assertThat(order.getUpdatedAt()).isEqualTo(paidAt);
    assertThat(order.getCreatedAt().value()).isEqualTo(CREATED_AT);
    assertThat(order.getVersion()).isOne();
    assertThat(order.getTotalAmount().value()).isEqualTo(150);
    var paid = outbox.assertPending(OrderPaid.class, orderId);
    assertThat(paid.orderId()).isEqualTo(order.getId());
    assertThat(paid.occurredOn()).isEqualTo(paidAt);
    assertThat(paid.metadata().get(OrderSnapshot.PREVIOUS_SNAPSHOT))
        .isEqualTo(created.metadata().get(OrderSnapshot.SNAPSHOT));
    var snapshot = Json.readValue(paid.metadata().get(OrderSnapshot.SNAPSHOT), OrderSnapshot.class);
    assertThat(snapshot).isEqualTo(OrderSnapshot.from(order));
  }

  @Test
  void execute_rejectsPaymentOneMillisecondAfterTheDeadline() {
    // Given a pending order with a ten-minute payment window
    String orderId = givenOrder();
    DateProvider.useFixedInstant(CREATED_AT.plusSeconds(600).plusMillis(1));

    // When payment arrives one millisecond after the deadline
    var output = updateOrder.execute(payment(orderId));

    // Then the order stays pending at version 0 and only OrderCreated remains in the outbox
    assertThat(output.getExitCode()).isEqualTo(ExitCode.REJECTED);
    assertThat(output.getErrorCode()).isEqualTo(OrderUseCaseErrorCode.ORDER_NOT_UPDATABLE);
    var order = orders.findById(OrderId.valueOf(orderId)).orElseThrow();
    assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    assertThat(order.getVersion()).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isOne();
    outbox.assertPending(OrderCreated.class, orderId);
  }

  @Test
  void execute_rejectsPaymentOfAnAlreadyCancelledOrder() {
    // Given an order that is already cancelled
    // Restore a cancelled order directly because there is no cancellation command on Order.
    String orderId = OrderId.create().value();
    long now = CREATED_AT.toEpochMilli();
    orders.save(
        Order.reconstitute(
            new Order.ReconstituteArgs(
                orderId,
                "Alice",
                OrderStatus.CANCELLED.value(),
                AggregateRoot.NO_VERSION,
                List.of(),
                now,
                now)));

    // When payment arrives within the ten-minute window
    var output = updateOrder.execute(payment(orderId));

    // Then the order stays cancelled and no payment event is recorded
    assertThat(output.getExitCode()).isEqualTo(ExitCode.REJECTED);
    assertThat(output.getErrorCode()).isEqualTo(OrderUseCaseErrorCode.ORDER_NOT_UPDATABLE);
    var order = orders.findById(OrderId.valueOf(orderId)).orElseThrow();
    assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }

  @Test
  void execute_repeatedPaymentKeepsTheOriginalTimeVersionAndEvent() {
    // Given the order was paid ten seconds after creation
    String orderId = givenOrder();
    DateProvider.useFixedInstant(CREATED_AT.plusSeconds(10));
    assertThat(updateOrder.execute(payment(orderId)).getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var first = outbox.assertPending(OrderPaid.class, orderId);
    DateProvider.useFixedInstant(CREATED_AT.plusSeconds(30));

    // When the same payment is submitted twenty seconds later
    var output = updateOrder.execute(payment(orderId));

    // Then the request succeeds with the original payment time, version and event intact
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isEqualTo(orderId);
    var order = orders.findById(OrderId.valueOf(orderId)).orElseThrow();
    assertThat(order.getUpdatedAt()).isEqualTo(CREATED_AT.plusSeconds(10));
    assertThat(order.getVersion()).isOne();
    assertThat(outbox.assertPending(OrderPaid.class, orderId)).isEqualTo(first);
  }

  @Test
  void execute_reportsAnUnknownOrder() {
    // Given no order matches the supplied ID
    // When a payment is submitted for that ID
    var output = updateOrder.execute(payment("missing"));

    // Then the service reports ORDER_NOT_FOUND and the outbox stays empty
    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(OrderUseCaseErrorCode.ORDER_NOT_FOUND);
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }

  private String givenOrder() {
    var item = new OrderItemInput().setProductName("Tea").setQuantity(2).setUnitPrice(75L);
    var input = new CreateOrderInput().setCustomerName("Alice").setItems(List.of(item));
    var output = createOrder.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return output.getId();
  }

  private UpdateOrderInput payment(String orderId) {
    return new UpdateOrderInput().setOrderId(orderId).setStatus(OrderStatusCode.PAID);
  }
}
