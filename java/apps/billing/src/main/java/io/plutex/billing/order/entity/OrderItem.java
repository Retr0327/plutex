package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.DateProvider;
import io.plutex.core.ddd.model.Entity;
import java.time.Instant;
import java.util.Objects;

public class OrderItem implements Entity<OrderItemId> {
  private OrderItemId id;
  private String productName;
  private Quantity quantity;
  private UnitPrice unitPrice;
  private Instant updatedAt;
  private final CreatedAt createdAt;

  protected OrderItem(
      OrderItemId id,
      String productName,
      Quantity quantity,
      UnitPrice unitPrice,
      Instant updatedAt,
      CreatedAt createdAt) {
    this.id = Objects.requireNonNull(id, "id");
    this.productName = Objects.requireNonNull(productName, "productName");
    this.quantity = Objects.requireNonNull(quantity, "quantity");
    this.unitPrice = Objects.requireNonNull(unitPrice, "unitPrice");
    this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
  }

  @Override
  public OrderItemId getId() {
    return id;
  }

  public String getProductName() {
    return productName;
  }

  public Quantity getQuantity() {
    return quantity;
  }

  public UnitPrice getUnitPrice() {
    return unitPrice;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public CreatedAt getCreatedAt() {
    return createdAt;
  }

  OrderItem changeQuantity(Integer quantity, Instant now) {
    Quantity next = Quantity.valueOf(quantity);
    if (this.quantity.equals(next)) {
      return this;
    }
    this.updatedAt = Objects.requireNonNull(now, "now");
    this.quantity = next;
    return this;
  }

  OrderItem reprice(Long unitPrice, Instant now) {
    UnitPrice next = UnitPrice.valueOf(unitPrice);
    if (this.unitPrice.equals(next)) {
      return this;
    }
    this.updatedAt = Objects.requireNonNull(now, "now");
    this.unitPrice = next;
    return this;
  }

  @Override
  public int hashCode() {
    // New serial IDs use 0, so distinct unsaved items must hash by object identity.
    if (!id.isPersisted()) {
      return System.identityHashCode(this);
    }
    return Objects.hash(getClass(), id);
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (Objects.isNull(obj) || getClass() != obj.getClass()) {
      return false;
    }
    OrderItem other = (OrderItem) obj;
    if (!id.isPersisted() || !other.id.isPersisted()) {
      return false;
    }
    return Objects.equals(id, other.id);
  }

  public record ReconstituteArgs(
      Long id,
      String productName,
      Integer quantity,
      Long unitPrice,
      long updatedAt,
      long createdAt) {}

  public static OrderItem from(ReconstituteArgs args) {
    Objects.requireNonNull(args, "args");
    OrderItemId id = OrderItemId.valueOf(args.id());
    Quantity quantity = Quantity.valueOf(args.quantity());
    UnitPrice unitPrice = UnitPrice.valueOf(args.unitPrice());
    return new OrderItem(
        id,
        args.productName(),
        quantity,
        unitPrice,
        Instant.ofEpochMilli(args.updatedAt()),
        CreatedAt.valueOf(args.createdAt()));
  }

  public record CreateArgs(String productName, Integer quantity, Long unitPrice) {}

  public static OrderItem create(CreateArgs args) {
    return create(args, DateProvider.now());
  }

  static OrderItem create(CreateArgs args, Instant now) {
    if (Objects.isNull(args)) {
      throw new IllegalArgumentException("Order item cannot be null");
    }
    if (Objects.isNull(args.productName()) || args.productName().isBlank()) {
      throw new IllegalArgumentException("Product name cannot be null or blank");
    }

    String normalizedProductName = args.productName().strip();
    OrderItemId id = OrderItemId.create();
    Quantity quantity = Quantity.valueOf(args.quantity());
    UnitPrice unitPrice = UnitPrice.valueOf(args.unitPrice());
    return new OrderItem(
        id, normalizedProductName, quantity, unitPrice, now, CreatedAt.valueOf(now));
  }
}
