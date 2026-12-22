package io.plutex.billing.order.adapter.out.persistence.projection;

import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.billing.order.usecase.port.OrderDto;
import io.plutex.billing.order.usecase.port.out.OrderData;
import io.plutex.billing.order.usecase.port.out.projection.OrderDtoProjection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class OrderDtoProjectionAdapter implements OrderDtoProjection {
  private final OrderJpaRepository orderJpaRepository;

  public OrderDtoProjectionAdapter(OrderJpaRepository orderJpaRepository) {
    this.orderJpaRepository = Objects.requireNonNull(orderJpaRepository);
  }

  @Override
  public Optional<OrderDto> query(OrderDtoProjectionInput input) {
    if (Objects.isNull(input.getOrderId())) {
      return Optional.empty();
    }
    Optional<OrderData> selected = orderJpaRepository.findWithItemsById(input.getOrderId());
    return selected.isEmpty() ? Optional.empty() : Optional.of(OrderDto.from(selected.get()));
  }

  @Override
  public List<OrderDto> queryByCustomerName(String customerName) {
    if (Objects.isNull(customerName) || customerName.isBlank()) {
      return List.of();
    }

    List<OrderData> orders =
        orderJpaRepository.findWithItemsByCustomerNameOrderByCreatedAtDescIdDesc(
            customerName.strip());
    List<OrderDto> result = new ArrayList<>(orders.size());
    for (OrderData order : orders) {
      result.add(OrderDto.from(order));
    }
    return result;
  }
}
