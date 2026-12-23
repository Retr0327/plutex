package io.plutex.billing.order.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.plutex.billing.order.entity.OrderEvents.OrderCreated;
import io.plutex.billing.order.entity.OrderEvents.OrderPaid;
import io.plutex.core.dbc.ClassInvariantViolationException;
import io.plutex.core.dbc.PreconditionViolationException;
import io.plutex.core.ddd.model.DateProvider;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Order Aggregate Contracts")
public class OrderContractTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");
  private static final Instant UPDATED_AT = CREATED_AT.plusSeconds(60);
  private static final OrderItem.CreateArgs TEA = new OrderItem.CreateArgs("Tea", 2, 75L);
  private static final OrderItem.CreateArgs CAKE = new OrderItem.CreateArgs("Cake", 1, 40L);

  @BeforeEach
  void fixCreationTime() {
    DateProvider.useFixedInstant(CREATED_AT);
  }

  @AfterEach
  void restoreClock() {
    DateProvider.useSystemTime();
  }

  private Order createPendingOrder(OrderItem.CreateArgs... items) {
    Order order = Order.create(new Order.CreateArgs("Alice", List.of(items)));
    order.clearDomainEvents();
    return order;
  }

  @Nested
  @DisplayName("create() Contracts")
  class CreateContracts {
    @Test
    @DisplayName("create() rejects null args")
    void create_rejects_null_args() {
      assertThatThrownBy(() -> Order.create(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("args");
    }

    @Test
    @DisplayName("create() requires the customer name")
    void create_rejects_null_customer_name() {
      assertThatThrownBy(() -> Order.create(new Order.CreateArgs(null)))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("customerName");
    }

    @Test
    @DisplayName("create() rejects a blank customer name")
    void create_rejects_blank_customer_name() {
      assertThrows(
          PreconditionViolationException.class, () -> Order.create(new Order.CreateArgs("  ")));
    }

    @Test
    @DisplayName("create() starts a pending order with the trimmed customer name")
    void create_ensures_status_is_PENDING() {
      Order order = Order.create(new Order.CreateArgs(" Alice "));

      assertThat(order.getId().value()).isNotBlank();
      assertThat(order.getCustomerName()).isEqualTo("Alice");
      assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
      assertThat(order.isPaid()).isFalse();
      assertThat(order.isCancelled()).isFalse();
      assertThat(order.getCreatedAt().value()).isEqualTo(CREATED_AT);
      assertThat(order.getUpdatedAt()).isEqualTo(CREATED_AT);
      assertThat(order.getItems().getItems()).isEmpty();
      assertThat(order.getTotalAmount().value()).isZero();
    }

    @Test
    @DisplayName("create() emits one OrderCreated with the initial items and their total")
    void create_emits_OrderCreated_event() {
      Order order = Order.create(new Order.CreateArgs("Alice", List.of(TEA, CAKE)));

      assertThat(order.getDomainEvents())
          .singleElement()
          .isInstanceOfSatisfying(
              OrderCreated.class,
              event -> {
                assertThat(event.orderId()).isEqualTo(order.getId());
                assertThat(event.source()).isEqualTo(order.getId().value());
                assertThat(event.totalAmount().value()).isEqualTo(190);
                assertThat(event.occurredOn()).isEqualTo(CREATED_AT);
                assertThat(event.metadata())
                    .containsEntry(OrderSnapshot.SNAPSHOT, OrderSnapshot.from(order).toJson())
                    .doesNotContainKey(OrderSnapshot.PREVIOUS_SNAPSHOT);
              });
    }
  }

  @Nested
  @DisplayName("reconstitute() Contracts")
  class ReconstituteContracts {
    @Test
    @DisplayName("reconstitute() rejects null args")
    void reconstitute_rejects_null_args() {
      assertThatThrownBy(() -> Order.reconstitute(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("args");
    }

    @Test
    @DisplayName("reconstitute() restores the stored version and items without pending changes")
    void reconstitute_ensures_stored_state_without_events() {
      long created = CREATED_AT.toEpochMilli();
      long updated = UPDATED_AT.toEpochMilli();
      var item = new OrderItem.ReconstituteArgs(42L, "Tea", 2, 75L, updated, created);
      var args =
          new Order.ReconstituteArgs(
              "order-1", "Alice", OrderStatus.PAID.value(), 7L, List.of(item), updated, created);

      Order order = Order.reconstitute(args);

      assertThat(order.getId().value()).isEqualTo("order-1");
      assertThat(order.getCustomerName()).isEqualTo("Alice");
      assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
      assertThat(order.getVersion()).isEqualTo(7L);
      assertThat(order.getCreatedAt().value()).isEqualTo(CREATED_AT);
      assertThat(order.getUpdatedAt()).isEqualTo(UPDATED_AT);
      assertThat(order.getTotalAmount().value()).isEqualTo(150);
      assertThat(order.getItems().getItems())
          .singleElement()
          .satisfies(
              restored -> {
                assertThat(restored.getId().value()).isEqualTo(42L);
                assertThat(restored.getId().isPersisted()).isTrue();
                assertThat(restored.getProductName()).isEqualTo("Tea");
                assertThat(restored.getQuantity().value()).isEqualTo(2);
                assertThat(restored.getUnitPrice().value()).isEqualTo(75L);
                assertThat(restored.getCreatedAt().value()).isEqualTo(CREATED_AT);
                assertThat(restored.getUpdatedAt()).isEqualTo(UPDATED_AT);
              });
      assertThat(order.getItems().hasChanges()).isFalse();
      assertThat(order.getDomainEvents()).isEmpty();
    }

    @Test
    @DisplayName("reconstitute() restores a cancelled order with no stored items")
    void reconstitute_ensures_missing_items_become_an_empty_collection() {
      var args =
          new Order.ReconstituteArgs(
              "order-1",
              "Alice",
              OrderStatus.CANCELLED.value(),
              3L,
              null,
              UPDATED_AT.toEpochMilli(),
              CREATED_AT.toEpochMilli());

      Order order = Order.reconstitute(args);

      assertThat(order.isCancelled()).isTrue();
      assertThat(order.isPaid()).isFalse();
      assertThat(order.getItems().getItems()).isEmpty();
      assertThat(order.getDomainEvents()).isEmpty();
    }

    @Test
    @DisplayName("A restored order rejects duplicate item IDs when its items are read")
    void reconstitute_rejects_duplicate_item_ids_on_access() {
      long created = CREATED_AT.toEpochMilli();
      var tea = new OrderItem.ReconstituteArgs(42L, "Tea", 2, 75L, created, created);
      var cake = new OrderItem.ReconstituteArgs(42L, "Cake", 1, 40L, created, created);
      var args =
          new Order.ReconstituteArgs(
              "order-1",
              "Alice",
              OrderStatus.PENDING.value(),
              1L,
              List.of(tea, cake),
              created,
              created);

      Order order = Order.reconstitute(args);

      assertThatThrownBy(order::getItems)
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("Duplicate item identity");
    }
  }

  @Nested
  @DisplayName("setCustomerName() Contracts")
  class SetCustomerNameContracts {
    @Test
    @DisplayName("setCustomerName() requires an existing modification time before renaming")
    void setCustomerName_rejects_missing_update_time() {
      Order order =
          new Order(
              OrderId.create(),
              "Alice",
              OrderStatus.PENDING,
              new OrderItemCollection(),
              null,
              CreatedAt.valueOf(CREATED_AT));

      assertThatThrownBy(() -> order.setCustomerName("Bob"))
          .isInstanceOf(ClassInvariantViolationException.class)
          .hasMessageContaining("Updated at");
      assertThat(order.getCustomerName()).isEqualTo("Alice");
    }

    @Test
    @DisplayName("setCustomerName() rejects a null customer name")
    void setCustomerName_rejects_null_customer_name() {
      Order order = createPendingOrder();

      assertThatThrownBy(() -> order.setCustomerName(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("customerName");
    }

    @Test
    @DisplayName("setCustomerName() rejects a blank name without changing the order")
    void setCustomerName_rejects_blank_customer_name() {
      Order order = createPendingOrder();
      DateProvider.useFixedInstant(UPDATED_AT);

      assertThrows(PreconditionViolationException.class, () -> order.setCustomerName("  "));

      assertThat(order.getCustomerName()).isEqualTo("Alice");
      assertThat(order.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    @DisplayName("setCustomerName() records the new name and modification time")
    void setCustomerName_ensures_new_name_and_update_time() {
      Order order = createPendingOrder();
      DateProvider.useFixedInstant(UPDATED_AT);

      order.setCustomerName("Bob");

      assertThat(order.getCustomerName()).isEqualTo("Bob");
      assertThat(order.getUpdatedAt()).isEqualTo(UPDATED_AT);
      assertThat(order.getCreatedAt().value()).isEqualTo(CREATED_AT);
    }

    @Test
    @DisplayName("setCustomerName() preserves the modification time for the same name")
    void setCustomerName_is_idempotent() {
      Order order = createPendingOrder();
      DateProvider.useFixedInstant(UPDATED_AT);

      order.setCustomerName("Alice");

      assertThat(order.getUpdatedAt()).isEqualTo(CREATED_AT);
      assertThat(order.getDomainEvents()).isEmpty();
    }
  }

  @Nested
  @DisplayName("paid() Contracts")
  class PaidContracts {
    @Test
    @DisplayName("paid() requires a valid order status before recording payment")
    void paid_rejects_missing_status() {
      Order order =
          new Order(
              OrderId.create(),
              "Alice",
              null,
              new OrderItemCollection(),
              CREATED_AT,
              CreatedAt.valueOf(CREATED_AT));

      assertThatThrownBy(order::paid)
          .isInstanceOf(ClassInvariantViolationException.class)
          .hasMessageContaining("Order status");
      assertThat(order.getDomainEvents()).isEmpty();
    }

    @Test
    @DisplayName("paid() marks the same order as paid at the time of payment")
    void paid_ensures_status_is_PAID() {
      Order order = createPendingOrder(TEA);
      DateProvider.useFixedInstant(UPDATED_AT);

      Order result = order.paid();

      assertThat(result).isSameAs(order);
      assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
      assertThat(order.isPaid()).isTrue();
      assertThat(order.getUpdatedAt()).isEqualTo(UPDATED_AT);
      assertThat(order.getCreatedAt().value()).isEqualTo(CREATED_AT);
      assertThat(order.getTotalAmount().value()).isEqualTo(150);
    }

    @Test
    @DisplayName("paid() emits one OrderPaid with the pending and paid snapshots")
    void paid_emits_OrderPaid_event() {
      Order order = createPendingOrder(TEA);
      String before = OrderSnapshot.from(order).toJson();
      DateProvider.useFixedInstant(UPDATED_AT);

      order.paid();

      assertThat(order.getDomainEvents())
          .singleElement()
          .isInstanceOfSatisfying(
              OrderPaid.class,
              event -> {
                assertThat(event.orderId()).isEqualTo(order.getId());
                assertThat(event.occurredOn()).isEqualTo(UPDATED_AT);
                assertThat(event.metadata())
                    .containsEntry(OrderSnapshot.PREVIOUS_SNAPSHOT, before)
                    .containsEntry(OrderSnapshot.SNAPSHOT, OrderSnapshot.from(order).toJson());
              });
    }

    @Test
    @DisplayName("paid() on a paid order preserves the first payment time and emits no event")
    void paid_is_idempotent() {
      Order order = createPendingOrder(TEA);
      DateProvider.useFixedInstant(UPDATED_AT);
      order.paid();
      order.clearDomainEvents();
      DateProvider.useFixedInstant(UPDATED_AT.plusSeconds(30));

      Order result = order.paid();

      assertThat(result).isSameAs(order);
      assertThat(order.isPaid()).isTrue();
      assertThat(order.getUpdatedAt()).isEqualTo(UPDATED_AT);
      assertThat(order.getDomainEvents()).isEmpty();
    }

    @Test
    @DisplayName("paid() appends OrderPaid after a pending OrderCreated")
    void paid_preserves_the_creation_event_before_payment() {
      Order order = Order.create(new Order.CreateArgs("Alice", List.of(TEA)));
      DateProvider.useFixedInstant(UPDATED_AT);

      order.paid();

      var mapper = OrderEvents.mapper();
      assertThat(order.getDomainEvents())
          .extracting(event -> mapper.toMappingType(event))
          .containsExactly(
              OrderEvents.MAPPING_TYPE_PREFIX + "OrderCreated",
              OrderEvents.MAPPING_TYPE_PREFIX + "OrderPaid");
    }
  }

  @Nested
  @DisplayName("addItems() Contracts")
  class AddItemsContracts {
    @Test
    @DisplayName("addItems() requires the order's item collection before adding a line")
    void addItems_rejects_missing_order_items() {
      Order order =
          new Order(
              OrderId.create(),
              "Alice",
              OrderStatus.PENDING,
              null,
              CREATED_AT,
              CreatedAt.valueOf(CREATED_AT));

      assertThatThrownBy(() -> order.addItems(List.of(TEA)))
          .isInstanceOf(ClassInvariantViolationException.class)
          .hasMessageContaining("Order items");
    }

    @Test
    @DisplayName("addItems() rejects a null collection")
    void addItems_rejects_null_collection() {
      Order order = createPendingOrder();

      assertThatThrownBy(() -> order.addItems(null))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("collection");
    }

    @Test
    @DisplayName("addItems() requires at least one item")
    void addItems_rejects_empty_collection() {
      Order order = createPendingOrder();

      assertThrows(PreconditionViolationException.class, () -> order.addItems(List.of()));
    }

    @Test
    @DisplayName("addItems() identifies a null item in the collection")
    void addItems_rejects_null_item() {
      Order order = createPendingOrder();

      assertThatThrownBy(() -> order.addItems(Collections.singletonList(null)))
          .isInstanceOf(PreconditionViolationException.class)
          .hasMessageContaining("item");
    }

    @ParameterizedTest(name = "product = {0}, quantity = {1}, unit price = {2}")
    @CsvSource({"' ', 1, 10", "Milk, 0, 10", "Milk, 1, -1"})
    @DisplayName("addItems() rejects an invalid second item without adding the first")
    void addItems_rejects_invalid_batch(String product, int quantity, long unitPrice) {
      Order order = createPendingOrder(TEA);
      var invalid = new OrderItem.CreateArgs(product, quantity, unitPrice);
      DateProvider.useFixedInstant(UPDATED_AT);

      assertThrows(IllegalArgumentException.class, () -> order.addItems(List.of(CAKE, invalid)));

      assertThat(order.getItems().getItems()).hasSize(1);
      assertThat(order.getTotalAmount().value()).isEqualTo(150);
      assertThat(order.getUpdatedAt()).isEqualTo(CREATED_AT);
    }

    @Test
    @DisplayName("addItems() appends each requested item and updates the total and time")
    void addItems_ensures_items_match_the_request() {
      Order order = createPendingOrder(TEA);
      var milk = new OrderItem.CreateArgs(" Milk ", 3, 20L);
      DateProvider.useFixedInstant(UPDATED_AT);

      Order result = order.addItems(List.of(CAKE, milk));

      assertThat(result).isSameAs(order);
      assertThat(order.getItems().getItems())
          .extracting(OrderItem::getProductName)
          .containsExactly("Tea", "Cake", "Milk");
      assertThat(order.getItems().getNewItems()).hasSize(3);
      OrderItem added = order.getItems().getItems().getLast();
      assertThat(added.getQuantity().value()).isEqualTo(3);
      assertThat(added.getUnitPrice().value()).isEqualTo(20L);
      assertThat(added.getCreatedAt().value()).isEqualTo(UPDATED_AT);
      assertThat(added.getUpdatedAt()).isEqualTo(UPDATED_AT);
      assertThat(order.getTotalAmount().value()).isEqualTo(250);
      assertThat(order.getUpdatedAt()).isEqualTo(UPDATED_AT);
    }

    @Test
    @DisplayName("addItems() accepts five distinct lines for the same product")
    void addItems_ensures_five_identical_lines_are_kept() {
      Order order = createPendingOrder();

      order.addItems(Collections.nCopies(5, TEA));

      assertThat(order.getItems().getItems()).hasSize(5);
      assertThat(order.getTotalAmount().value()).isEqualTo(750);
    }

    @Test
    @DisplayName("addItems() rolls back the fifth line when the sixth exceeds the limit")
    void addItems_rejects_the_entire_batch_when_it_exceeds_five_lines() {
      Order order = createPendingOrder(TEA, TEA, TEA, TEA);
      var originalItems = order.getItems().getItems();
      DateProvider.useFixedInstant(UPDATED_AT);

      assertThrows(IllegalArgumentException.class, () -> order.addItems(List.of(CAKE, CAKE)));

      assertThat(order.getItems().getItems()).containsExactlyElementsOf(originalItems);
      assertThat(order.getItems().getNewItems()).containsExactlyElementsOf(originalItems);
      assertThat(order.getTotalAmount().value()).isEqualTo(600);
      assertThat(order.getUpdatedAt()).isEqualTo(CREATED_AT);
      assertThat(order.getDomainEvents()).isEmpty();
    }
  }
}
