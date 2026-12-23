package io.plutex.billing.order.entity;

import io.plutex.core.ddd.model.TrackedCollection;
import java.util.Collection;
import java.util.Objects;

public class OrderItemCollection extends TrackedCollection<OrderItem> {
  public static final int MAX_LINE_ITEMS = 5;

  protected OrderItemCollection() {
    super();
  }

  protected OrderItemCollection(Collection<OrderItem> initial) {
    super(initial);
  }

  @Override
  protected boolean isSameItem(OrderItem left, OrderItem right) {
    return left.equals(right);
  }

  @Override
  public void add(OrderItem item) {
    Objects.requireNonNull(item, "Order item cannot be null");
    if (exists(item)) {
      throw new IllegalArgumentException("Order item already exists");
    }
    if (getSize() >= MAX_LINE_ITEMS) {
      throw new IllegalArgumentException("Order cannot exceed " + MAX_LINE_ITEMS + " items");
    }
    super.add(item);
  }
}
