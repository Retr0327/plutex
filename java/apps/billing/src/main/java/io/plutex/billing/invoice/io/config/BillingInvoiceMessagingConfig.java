package io.plutex.billing.invoice.io.config;

import io.plutex.billing.common.adapter.in.messaging.BillingMessagingQueues;
import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.billing.invoice.adapter.in.messaging.internal.ProcessOrderEventsMessageController;
import io.plutex.billing.invoice.adapter.in.messaging.internal.PublishRecordChangedToAuditBcMessageController;
import io.plutex.billing.invoice.entity.InvoiceEvents;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoiceCreatedPublishRecordChangedNotifier;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoicePaidPublishRecordChangedNotifier;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderCreatedCreateInvoiceReactor;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderPaidMarkInvoiceAsPaidReactor;
import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.core.message.subscription.EventSubscriptions;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingInvoiceMessagingConfig {
  private final DomainEventMapper domainEventMapper;

  public BillingInvoiceMessagingConfig(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper) {
    this.domainEventMapper = domainEventMapper;
  }

  @Bean
  public ConsumerRegistration orderEventsForInvoiceConsumer(
      WhenOrderCreatedCreateInvoiceReactor whenOrderCreatedCreateInvoiceReactor,
      WhenOrderPaidMarkInvoiceAsPaidReactor whenOrderPaidMarkInvoiceAsPaidReactor) {

    var subscription =
        EventSubscriptions.internal(
            BillingMessagingQueues.InternalDomainEvent.INVOICE_SYNC_FROM_ORDER,
            domainEventMapper,
            Set.of(OrderEvents.OrderCreated.class, OrderEvents.OrderPaid.class));

    var controller =
        new ProcessOrderEventsMessageController(
            domainEventMapper,
            whenOrderCreatedCreateInvoiceReactor,
            whenOrderPaidMarkInvoiceAsPaidReactor);

    return new ConsumerRegistration(subscription, controller);
  }

  @Bean
  public ConsumerRegistration invoiceEventsForAuditBcConsumer(
      WhenInvoiceCreatedPublishRecordChangedNotifier whenInvoiceCreatedPublishRecordChangedNotifier,
      WhenInvoicePaidPublishRecordChangedNotifier whenInvoicePaidPublishRecordChangedNotifier) {

    var subscription =
        EventSubscriptions.internal(
            BillingMessagingQueues.InternalDomainEvent.INVOICE_PUBLISH_RECORD_CHANGED,
            domainEventMapper,
            Set.of(InvoiceEvents.InvoiceCreated.class, InvoiceEvents.InvoicePaid.class));

    var controller =
        new PublishRecordChangedToAuditBcMessageController(
            domainEventMapper,
            whenInvoiceCreatedPublishRecordChangedNotifier,
            whenInvoicePaidPublishRecordChangedNotifier);

    return new ConsumerRegistration(subscription, controller);
  }
  ;
}
