package io.plutex.billing.order.io.config;

import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.billing.order.adapter.out.persistence.jpa.OrderItemJpaRepository;
import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.billing.order.adapter.out.persistence.repository.OrderRepositoryPeer;
import io.plutex.billing.order.entity.Order;
import io.plutex.billing.order.entity.OrderId;
import io.plutex.billing.order.usecase.port.OrderMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.core.ddd.usecase.port.out.repository.impl.AggregateRootDataRepository;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxRepositoryPeer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingOrderRepositoryInjection {
  @Bean
  public OrderRepositoryPeer orderRepositoryPeer(
      OrderJpaRepository orderJpaRepository, OrderItemJpaRepository orderItemJpaRepository) {
    return new OrderRepositoryPeer(orderJpaRepository, orderItemJpaRepository);
  }

  @Bean
  public Repository<Order, OrderId> orderRepository(
      OrderRepositoryPeer oRepositoryPeer,
      OutboxRepositoryPeer.Factory outboxRepositoryPeerFactory,
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper) {
    return AggregateRootDataRepository.create(
        outboxRepositoryPeerFactory.wrap(oRepositoryPeer), new OrderMapper(domainEventMapper));
  }
}
