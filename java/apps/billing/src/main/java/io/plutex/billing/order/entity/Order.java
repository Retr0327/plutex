package io.plutex.billing.order.entity;

import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.model.AggregateRoot;
import io.plutex.core.ddd.model.DateProvider;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.model.TrackedCollection.TrackedCollectionView;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class Order extends AggregateRoot<OrderId, InternalDomainEvent> {
  private OrderId id;
  private String customerName;
  private OrderStatus status;
  private OrderItemCollection items;
  private Instant updatedAt;
  private CreatedAt createdAt;

  protected Order(
      OrderId id,
      String customerName,
      OrderStatus status,
      OrderItemCollection items,
      Instant updatedAt,
      CreatedAt createdAt) {
    super();
    this.id = id;
    this.customerName = customerName;
    this.status = status;
    this.items = items;
    this.updatedAt = updatedAt;
    this.createdAt = createdAt;
  }

  public record CreateArgs(String customerName, Collection<OrderItem.CreateArgs> items) {
    public CreateArgs(String customerName) {
      this(customerName, null);
    }
  }

  public static Order create(CreateArgs args) {
    Contract.requireNotNull("args", args);
    Contract.requireNotNull("customerName", args.customerName());
    Contract.require("Customer name not blank", () -> _notBlank(args.customerName()));

    OrderId id = OrderId.create();
    String customerName = args.customerName().strip();
    Instant now = DateProvider.now();
    Order order =
        new Order(
            id,
            customerName,
            OrderStatus.PENDING,
            new OrderItemCollection(),
            now,
            CreatedAt.valueOf(now));

    if (Objects.nonNull(args.items()) && !args.items().isEmpty()) {
      order.addItems(args.items(), now);
    }

    order.ensureInvariant();

    TotalAmount total = order.getTotalAmount();
    String snapshot = OrderSnapshot.from(order).toJson();
    order.apply(
        new OrderEvents.OrderCreated(
            id, total, UUID.randomUUID(), now, Map.of(OrderSnapshot.SNAPSHOT, snapshot)));

    Contract.ensure("New order is pending", order::_orderPending);
    Contract.ensure(
        String.format("Customer name is '%s'", customerName),
        () -> order._customerNameMatches(customerName));
    Contract.ensure(
        "An OrderCreated event is generated correctly",
        () -> order._orderCreatedEventGenerated(total));
    return order;
  }

  public record ReconstituteArgs(
      String id,
      String customerName,
      int status,
      long version,
      Collection<OrderItem.ReconstituteArgs> items,
      long updatedAt,
      long createdAt) {}

  public static Order reconstitute(ReconstituteArgs args) {
    Contract.requireNotNull("args", args);

    OrderId id = OrderId.valueOf(args.id());
    OrderStatus status = OrderStatus.valueOf(args.status());
    List<OrderItem> restoredItems = new ArrayList<>();
    if (Objects.nonNull(args.items())) {
      for (var item : args.items()) {
        restoredItems.add(OrderItem.from(item));
      }
    }

    Order order =
        new Order(
            id,
            args.customerName(),
            status,
            new OrderItemCollection(restoredItems),
            Instant.ofEpochMilli(args.updatedAt()),
            CreatedAt.valueOf(args.createdAt()));

    order.setVersion(args.version());
    order.ensureInvariant();

    Contract.ensure(
        String.format("Order version is '%d'", args.version()),
        () -> order._versionMatches(args.version()));
    Contract.ensure("Restoring an order records no events", order::_noEventsRecorded);
    return order;
  }

  @Override
  public OrderId getId() {
    return id;
  }

  public String getCustomerName() {
    return customerName;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public boolean isCancelled() {
    return status == OrderStatus.CANCELLED;
  }

  public boolean isPaid() {
    return status == OrderStatus.PAID;
  }

  public TrackedCollectionView<OrderItem> getItems() {
    return items.asReadOnly();
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public CreatedAt getCreatedAt() {
    return createdAt;
  }

  public TotalAmount getTotalAmount() {
    return TotalAmount.valueOf(items.getItems());
  }

  public void setCustomerName(String customerName) {
    Contract.requireNotNull("customerName", customerName);
    Contract.require("Customer name not blank", () -> _notBlank(customerName));
    ensureInvariant();

    if (Objects.equals(this.customerName, customerName)) {
      return;
    }

    Instant now = DateProvider.now();
    this.customerName = customerName;
    this.updatedAt = now;

    ensureInvariant();
    Contract.ensure(
        String.format("Customer name is '%s'", customerName),
        () -> _customerNameMatches(customerName));
    Contract.ensure("Updated at matches modification time", () -> _updatedAtMatches(now));
  }

  public Order paid() {
    ensureInvariant();

    if (isPaid()) {
      return this;
    }

    int previousEventCount = getDomainEventSize();
    Instant now = DateProvider.now();
    String previousSnapshot = OrderSnapshot.from(this).toJson();

    this.status = OrderStatus.PAID;
    this.updatedAt = now;

    ensureInvariant();
    String snapshot = OrderSnapshot.from(this).toJson();
    apply(
        new OrderEvents.OrderPaid(
            id,
            UUID.randomUUID(),
            now,
            Map.of(
                OrderSnapshot.PREVIOUS_SNAPSHOT,
                previousSnapshot,
                OrderSnapshot.SNAPSHOT,
                snapshot)));

    Contract.ensure("Order is paid", this::_orderPaid);
    Contract.ensure("Updated at matches payment time", () -> _updatedAtMatches(now));
    Contract.ensure(
        "One OrderPaid event is recorded for this order",
        () -> _orderPaidEventGenerated(previousEventCount));
    return this;
  }

  public Order addItems(Collection<OrderItem.CreateArgs> collection) {
    return addItems(collection, DateProvider.now());
  }

  private Order addItems(Collection<OrderItem.CreateArgs> collection, Instant now) {
    Contract.requireNotNull("collection", collection);
    Contract.require("Order items cannot be empty", () -> _hasItems(collection));

    ensureInvariant();

    var requested = new ArrayList<>(collection);
    if (requested.isEmpty()) {
      return this;
    }

    List<OrderItem> candidates = new ArrayList<>(requested.size());
    for (var item : requested) {
      Contract.requireNotNull("item", item);
      candidates.add(OrderItem.create(item, now));
    }

    var snapshot = items.createSnapshot();
    int previousSize = snapshot.current().size();
    Instant previousUpdatedAt = updatedAt;

    try {
      candidates.forEach(items::add);
      this.updatedAt = now;
      ensureInvariant();

      Contract.ensure(
          String.format("Item count increases by '%d'", requested.size()),
          () -> _itemCountMatches(previousSize + requested.size()));
      Contract.ensure(
          "All newly created items exist in the order", () -> _containsAllItems(candidates));
      Contract.ensure(
          "Added items match the requested items", () -> _itemsMatch(requested, candidates));
      Contract.ensure("Updated at matches modification time", () -> _updatedAtMatches(now));
    } catch (RuntimeException error) {
      items.restoreSnapshot(snapshot);
      this.updatedAt = previousUpdatedAt;
      throw error;
    }
    return this;
  }

  protected void ensureInvariant() {
    Contract.invariantNotNull("Order id", id);
    Contract.invariantNotNull("Order status", status);
    Contract.invariantNotNull("Order items", items);
    Contract.invariantNotNull("Created at", createdAt);
    Contract.invariantNotNull("Updated at", updatedAt);
  }

  private static boolean _notBlank(String name) {
    return Objects.nonNull(name) && !name.isBlank();
  }

  private static boolean _hasItems(Collection<OrderItem.CreateArgs> collection) {
    return Objects.nonNull(collection) && !collection.isEmpty();
  }

  private boolean _customerNameMatches(String expected) {
    return Objects.equals(customerName, expected);
  }

  private boolean _orderPending() {
    return status == OrderStatus.PENDING;
  }

  private boolean _orderPaid() {
    return isPaid();
  }

  private boolean _updatedAtMatches(Instant expected) {
    return Objects.equals(updatedAt, expected);
  }

  private boolean _versionMatches(long expected) {
    return getVersion() == expected;
  }

  private boolean _noEventsRecorded() {
    return getDomainEventSize() == 0;
  }

  private boolean _itemCountMatches(int expected) {
    return items.getItems().size() == expected;
  }

  private boolean _containsAllItems(List<OrderItem> expected) {
    return items.getItems().containsAll(expected);
  }

  private boolean _itemsMatch(List<OrderItem.CreateArgs> requested, List<OrderItem> candidates) {
    if (requested.size() != candidates.size()) {
      return false;
    }
    for (int i = 0; i < requested.size(); i++) {
      if (!_itemMatches(candidates.get(i), requested.get(i))) {
        return false;
      }
    }
    return true;
  }

  private boolean _itemMatches(OrderItem item, OrderItem.CreateArgs expected) {
    return Objects.equals(item.getProductName(), expected.productName().strip())
        && Objects.equals(item.getQuantity().value(), expected.quantity())
        && Objects.equals(item.getUnitPrice().value(), expected.unitPrice());
  }

  private boolean _orderPaidEventGenerated(int previousEventCount) {
    return getDomainEventSize() == previousEventCount + 1
        && getLastDomainEvent().orElse(null) instanceof OrderEvents.OrderPaid event
        && id.equals(event.orderId())
        && updatedAt.equals(event.occurredOn());
  }

  private boolean _orderCreatedEventGenerated(TotalAmount total) {
    return getDomainEventSize() == 1
        && getLastDomainEvent().orElse(null) instanceof OrderEvents.OrderCreated event
        && id.equals(event.orderId())
        && total.equals(event.totalAmount());
  }
}
