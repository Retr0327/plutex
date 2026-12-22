package io.plutex.billing.order.usecase.port;

import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderItem;
import io.plutex.billing.order.entity.OrderItemId;
import io.plutex.billing.order.usecase.port.out.OrderData;
import io.plutex.billing.order.usecase.port.out.OrderItemData;
import io.plutex.core.ddd.model.TrackedCollection.TrackedCollectionView;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.out.repository.impl.AggregateRootDataMapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class OrderMapper implements AggregateRootDataMapper<Order, OrderData> {
  private final DomainEventMapper domainEventMapper;

  public OrderMapper(DomainEventMapper domainEventMapper) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
  }

  @Override
  public Order toDomain(OrderData orderData) {
    Objects.requireNonNull(orderData);

    Collection<OrderItemData> orderItemDataList = orderData.getItems();
    Collection<OrderItem.ReconstituteArgs> itemArgs =
        Objects.isNull(orderItemDataList)
            ? null
            : orderItemDataList.stream()
                .map(
                    orderItemData ->
                        new OrderItem.ReconstituteArgs(
                            orderItemData.getId(),
                            orderItemData.getProductName(),
                            orderItemData.getQuantity(),
                            orderItemData.getUnitPrice(),
                            orderItemData.getUpdatedAt(),
                            orderItemData.getCreatedAt()))
                .toList();

    Order order =
        Order.reconstitute(
            new Order.ReconstituteArgs(
                orderData.getId(),
                orderData.getCustomerName(),
                orderData.getStatus(),
                orderData.getVersion(),
                itemArgs,
                orderData.getUpdatedAt(),
                orderData.getCreatedAt()));

    order.clearDomainEvents();
    return order;
  }

  @Override
  public OrderData toData(Order order) {
    Objects.requireNonNull(order);

    TrackedCollectionView<OrderItem> orderItems = order.getItems();
    List<OrderItem> changedOrderItems = new ArrayList<>(orderItems.getNewItems());
    changedOrderItems.addAll(
        orderItems.getModifiedItems().stream().filter(item -> item.getId().isPersisted()).toList());

    List<OrderItemData> orderItemDataList = new ArrayList<>();
    List<OrderItemData> orderItemDataListToSave = new ArrayList<>();

    for (OrderItem item : orderItems.getItems()) {
      OrderItemData row =
          new OrderItemData()
              .setOrderId(order.getId().value())
              .setProductName(item.getProductName())
              .setQuantity(item.getQuantity().value())
              .setUnitPrice(item.getUnitPrice().value())
              .setUpdatedAt(item.getUpdatedAt().toEpochMilli())
              .setCreatedAt(item.getCreatedAt().value().toEpochMilli());

      if (item.getId().isPersisted()) {
        row.setId(item.getId().value());
      }

      orderItemDataList.add(row);
      if (changedOrderItems.contains(item)) {
        orderItemDataListToSave.add(row);
      }
    }

    List<Long> removedOrderItemIds = new ArrayList<>();
    for (OrderItem item : orderItems.getRemovedItems()) {
      OrderItemId id = item.getId();
      if (id.isPersisted()) {
        removedOrderItemIds.add(id.value());
      }
    }

    OrderData data =
        new OrderData()
            .setId(order.getId().value())
            .setCustomerName(order.getCustomerName())
            .setStatus(order.getStatus().value())
            .setVersion(order.getVersion())
            .setUpdatedAt(order.getUpdatedAt().toEpochMilli())
            .setCreatedAt(order.getCreatedAt().value().toEpochMilli())
            .setItems(orderItemDataList)
            .setItemsToSave(orderItemDataListToSave)
            .setRemovedItemIds(removedOrderItemIds);

    data.setDomainEventDataList(domainEventMapper.toData(order.getDomainEvents()));
    return data;
  }
}
