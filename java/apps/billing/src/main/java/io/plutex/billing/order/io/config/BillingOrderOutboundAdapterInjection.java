package io.plutex.billing.order.io.config;

import io.plutex.billing.order.adapter.out.persistence.inquiry.CheckOrderExistenceByOrderIdInquiryAdapter;
import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.billing.order.adapter.out.persistence.projection.OrderDtoProjectionAdapter;
import io.plutex.billing.order.usecase.port.out.inquiry.CheckOrderExistenceByOrderIdInquiry;
import io.plutex.billing.order.usecase.port.out.projection.OrderDtoProjection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingOrderOutboundAdapterInjection {
  @Bean
  public OrderDtoProjection orderDtoProjection(OrderJpaRepository orderJpaRepository) {
    return new OrderDtoProjectionAdapter(orderJpaRepository);
  }

  @Bean
  public CheckOrderExistenceByOrderIdInquiry checkOrderExistenceByOrderIdInquiry(
      OrderJpaRepository orderJpaRepository) {
    return new CheckOrderExistenceByOrderIdInquiryAdapter(orderJpaRepository);
  }
}
