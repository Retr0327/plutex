package io.plutex.billing.order.adapter.out.persistence.inquiry;

import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.billing.order.usecase.port.out.inquiry.CheckOrderExistenceByOrderIdInquiry;
import java.util.Objects;

public class CheckOrderExistenceByOrderIdInquiryAdapter
    implements CheckOrderExistenceByOrderIdInquiry {
  private final OrderJpaRepository orderJpaRepository;

  public CheckOrderExistenceByOrderIdInquiryAdapter(OrderJpaRepository orderJpaRepository) {
    this.orderJpaRepository = Objects.requireNonNull(orderJpaRepository);
  }

  @Override
  public Boolean query(CheckOrderExistenceByOrderIdInquiryInput input) {
    return Objects.isNull(input.getOrderId())
        ? Boolean.FALSE
        : orderJpaRepository.existsById(input.getOrderId());
  }
}
