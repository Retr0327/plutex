package io.plutex.billing.order.io.config;

import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.usecase.port.in.CreateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.GetOrderUseCase;
import io.plutex.billing.order.usecase.port.in.UpdateOrderUseCase;
import io.plutex.billing.order.usecase.port.in.WhenOrderCreatedPublishRecordChangedNotifier;
import io.plutex.billing.order.usecase.port.in.WhenOrderPaidPublishRecordChangedNotifier;
import io.plutex.billing.order.usecase.port.out.inquiry.CheckOrderExistenceByOrderIdInquiry;
import io.plutex.billing.order.usecase.port.out.projection.OrderDtoProjection;
import io.plutex.billing.order.usecase.service.CreateOrderService;
import io.plutex.billing.order.usecase.service.GetOrderService;
import io.plutex.billing.order.usecase.service.PublishRecordChangedNotifierWhenOrderCreatedService;
import io.plutex.billing.order.usecase.service.PublishRecordChangedNotifierWhenOrderPaidService;
import io.plutex.billing.order.usecase.service.UpdateOrderService;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingOrderUseCaseInjection {
  @Bean
  public GetOrderUseCase getOrderUseCase(OrderDtoProjection orderDtoProjection) {
    return new GetOrderService(orderDtoProjection);
  }

  @Bean
  public CreateOrderUseCase createOrderUseCase(
      Repository<Order, OrderId> orderRepository,
      CheckOrderExistenceByOrderIdInquiry checkOrderExistenceByOrderIdInquiry) {
    return new CreateOrderService(orderRepository, checkOrderExistenceByOrderIdInquiry);
  }

  @Bean
  public UpdateOrderUseCase updateOrderUseCase(Repository<Order, OrderId> orderRepository) {
    return new UpdateOrderService(orderRepository);
  }

  @Bean
  public WhenOrderCreatedPublishRecordChangedNotifier whenOrderCreatedPublishRecordChangedNotifier(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper,
      ExternalDomainEventPublisher<ExternalDomainEvent> domainEventPublisher) {
    return new PublishRecordChangedNotifierWhenOrderCreatedService(
        domainEventMapper, domainEventPublisher);
  }

  @Bean
  public WhenOrderPaidPublishRecordChangedNotifier whenOrderPaidPublishRecordChangedNotifier(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper,
      ExternalDomainEventPublisher<ExternalDomainEvent> domainEventPublisher) {
    return new PublishRecordChangedNotifierWhenOrderPaidService(
        domainEventMapper, domainEventPublisher);
  }
}
