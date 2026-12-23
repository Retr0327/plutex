package io.plutex.billing.order.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.entity.OrderSnapshot;
import io.plutex.billing.order.entity.OrderStatus;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase.CreateOrderInput.OrderItemInput;
import io.plutex.billing.order.usecase.port.in.OrderUseCaseErrorCode;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.common.json.Json;
import io.plutex.core.dbc.PreconditionViolationException;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.ddd.usecase.port.out.repository.RepositoryException;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
class CreateOrderServiceTest {
  @Autowired
  private CreateOrderUseCase createOrder;

  @Autowired
  private Repository<Order, OrderId> orders;

  @Autowired
  private OutboxAssertions outbox;

  @Autowired
  private JdbcTemplate jdbc;

  @Test
  void execute_storesAPendingOrderAndRecordsItsTotalAndInitialSnapshot() {
    // Given an order for tea and cake with extra spaces around "Alice" and "Tea"
    var input =
        new CreateOrderInput()
            .setCustomerName(" Alice ")
            .setItems(List.of(item(" Tea ", 2, 75), item("Cake", 1, 40)));

    // When Alice places the order
    var output = createOrder.execute(input);

    // Then the order is pending, its total is 190 and the snapshot uses trimmed names
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isNotBlank();
    var order = orders.findById(OrderId.valueOf(output.getId())).orElseThrow();
    assertThat(order.getCustomerName()).isEqualTo("Alice");
    assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    assertThat(order.getTotalAmount().value()).isEqualTo(190);
    assertThat(order.getUpdatedAt()).isEqualTo(order.getCreatedAt().value());
    var items =
        List.of(new OrderSnapshot.Item("Tea", 2, 75), new OrderSnapshot.Item("Cake", 1, 40));
    assertThat(OrderSnapshot.from(order).items()).containsExactlyInAnyOrderElementsOf(items);

    var event = outbox.assertPending(OrderCreated.class, output.getId());
    assertThat(event.orderId()).isEqualTo(order.getId());
    assertThat(event.totalAmount().value()).isEqualTo(190);
    long createdAt = order.getCreatedAt().value().toEpochMilli();
    assertThat(event.occurredOn().toEpochMilli()).isEqualTo(createdAt);
    var snapshot =
        Json.readValue(event.metadata().get(OrderSnapshot.SNAPSHOT), OrderSnapshot.class);
    assertThat(snapshot)
        .isEqualTo(
            new OrderSnapshot(output.getId(), "Alice", "PENDING", createdAt, createdAt, items));
  }

  @Test
  void execute_acceptsAnEmptyOrderWithZeroTotal() {
    // Given an order request with an empty item list
    var input = new CreateOrderInput().setCustomerName("Alice").setItems(List.of());

    // When Alice places the order
    var output = createOrder.execute(input);

    // Then the order has no items and OrderCreated reports a zero total
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var order = orders.findById(OrderId.valueOf(output.getId())).orElseThrow();
    assertThat(order.getItems().getItems()).isEmpty();
    assertThat(outbox.assertPending(OrderCreated.class, output.getId()).totalAmount().value())
        .isZero();
  }

  @Test
  void execute_acceptsTheLargestOrderTotal() {
    // Given one item priced at the largest supported order total
    var input =
        new CreateOrderInput()
            .setCustomerName("Alice")
            .setItems(List.of(item("Tea", 1, Integer.MAX_VALUE)));

    // When the order is created
    var output = createOrder.execute(input);

    // Then both the stored order and OrderCreated retain the full amount
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var order = orders.findById(OrderId.valueOf(output.getId())).orElseThrow();
    assertThat(order.getTotalAmount().value()).isEqualTo(Integer.MAX_VALUE);
    var created = outbox.assertPending(OrderCreated.class, output.getId());
    assertThat(created.totalAmount().value()).isEqualTo(Integer.MAX_VALUE);
  }

  @Test
  void execute_keepsFiveIdenticalLinesAsDistinctItems() {
    // Given five separate lines for the same product at the same price
    var input =
        new CreateOrderInput()
            .setCustomerName("Alice")
            .setItems(Collections.nCopies(5, item("Tea", 1, 75)));

    // When Alice places the order
    var output = createOrder.execute(input);

    // Then all five lines remain distinct and contribute to the total of 375
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    var order = orders.findById(OrderId.valueOf(output.getId())).orElseThrow();
    assertThat(order.getItems().getItems()).hasSize(5);
    assertThat(outbox.assertPending(OrderCreated.class, output.getId()).totalAmount().value())
        .isEqualTo(375);
  }

  @Test
  void execute_rejectsASixthLineWithoutStoringTheFirstFive() {
    // Given a limit of five lines per order
    var input =
        new CreateOrderInput()
            .setCustomerName("Alice")
            .setItems(Collections.nCopies(6, item("Tea", 1, 75)));

    // When Alice submits six lines in one order
    assertThatThrownBy(() -> createOrder.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);

    // Then the entire order is rejected and the outbox stays empty
    assertNothingStored();
  }

  @ParameterizedTest(name = "invalid product=[{0}], quantity={1}, price={2}")
  @CsvSource({
    "' ', 1, 75",
    "Tea, 0, 75",
    "Tea, 1, -1",
    "Tea, 2, 1073741824",
    "Tea, 4, 4611686018427387904" // The product wraps to zero without checked multiplication.
  })
  void execute_rejectsInvalidItemsAndTotals(String product, int quantity, long price) {
    // Given a line with invalid item details or a total that would overflow
    var input =
        new CreateOrderInput()
            .setCustomerName("Alice")
            .setItems(List.of(item(product, quantity, price)));

    // When Alice submits the order
    assertThatThrownBy(() -> createOrder.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);

    // Then no order, item or event is stored
    assertNothingStored();
  }

  @Test
  void execute_rejectsANullLineWithoutStoringTheOrder() {
    // Given a null entry in the list of order lines
    var input =
        new CreateOrderInput().setCustomerName("Alice").setItems(Collections.singletonList(null));

    // When Alice submits the order
    assertThatThrownBy(() -> createOrder.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(PreconditionViolationException.class);

    // Then the order is rejected without saving any items or events
    assertNothingStored();
  }

  @Test
  void execute_rejectsABlankCustomerName() {
    // Given a customer name containing only spaces
    var input = new CreateOrderInput().setCustomerName("  ").setItems(List.of());

    // When the customer places an order
    assertThatThrownBy(() -> createOrder.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(PreconditionViolationException.class);

    // Then no order, item or event is stored
    assertNothingStored();
  }

  @Test
  void execute_rollsBackTheWholeOrderWhenTheSecondItemCannotBeStored() {
    // Given a valid first item and a second item whose name exceeds the column limit
    // order_items.product_name is VARCHAR(255).
    var input =
        new CreateOrderInput()
            .setCustomerName("Alice")
            .setItems(List.of(item("Tea", 1, 75), item("x".repeat(256), 1, 40)));

    // When the database rejects the second item
    assertThatThrownBy(() -> createOrder.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(RepositoryException.class);

    // Then the whole order is rolled back and the outbox stays empty
    assertNothingStored();
  }

  @Test
  void execute_reportsAConflictWhenTheGeneratedOrderIdIsTaken() {
    // Given an existing order already uses the generated ID
    // The caller cannot choose the generated UUID. Simulate a collision at the inquiry port.
    CreateOrderUseCase withCollision = new CreateOrderService(orders, input -> true);
    var input = new CreateOrderInput().setCustomerName("Alice").setItems(List.of());

    // When the service tries to create another order with that ID
    var output = withCollision.execute(input);

    // Then it reports ORDER_CONFLICT without storing a new order or event
    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(OrderUseCaseErrorCode.ORDER_CONFLICT);
    assertNothingStored();
  }

  private OrderItemInput item(String name, int quantity, long unitPrice) {
    return new OrderItemInput().setProductName(name).setQuantity(quantity).setUnitPrice(unitPrice);
  }

  private void assertNothingStored() {
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "orders")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "order_items")).isZero();
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }
}
