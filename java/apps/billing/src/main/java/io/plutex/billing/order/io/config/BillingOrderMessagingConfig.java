package io.plutex.billing.order.io.config;

import io.plutex.billing.common.adapter.in.messaging.BillingMessagingQueues;
import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.billing.order.adapter.in.messaging.internal.PublishRecordChangedToAuditBcMessageController;
import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.billing.order.usecase.port.in.WhenOrderCreatedPublishRecordChangedNotifier;
import io.plutex.billing.order.usecase.port.in.WhenOrderPaidPublishRecordChangedNotifier;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.core.message.subscription.EventSubscriptions;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingOrderMessagingConfig {
  private final DomainEventMapper domainEventMapper;

  public BillingOrderMessagingConfig(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper) {
    this.domainEventMapper = domainEventMapper;
  }

  @Bean
  public ConsumerRegistration orderEventsForAuditBcConsumer(
      WhenOrderCreatedPublishRecordChangedNotifier whenOrderCreatedPublishRecordChangedNotifier,
      WhenOrderPaidPublishRecordChangedNotifier whenOrderPaidPublishRecordChangedNotifier) {

    var subscription =
        EventSubscriptions.internal(
            BillingMessagingQueues.InternalDomainEvent.ORDER_PUBLISH_RECORD_CHANGED,
            domainEventMapper,
            Set.of(OrderEvents.OrderCreated.class, OrderEvents.OrderPaid.class));

    var controller =
        new PublishRecordChangedToAuditBcMessageController(
            domainEventMapper,
            whenOrderCreatedPublishRecordChangedNotifier,
            whenOrderPaidPublishRecordChangedNotifier);

    return new ConsumerRegistration(subscription, controller);
  }
}
