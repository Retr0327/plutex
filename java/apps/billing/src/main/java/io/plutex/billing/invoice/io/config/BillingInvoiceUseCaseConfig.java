package io.plutex.billing.invoice.io.config;

import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.UpdateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoiceCreatedPublishRecordChangedNotifier;
import io.plutex.billing.invoice.usecase.port.in.WhenInvoicePaidPublishRecordChangedNotifier;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderCreatedCreateInvoiceReactor;
import io.plutex.billing.invoice.usecase.port.in.WhenOrderPaidMarkInvoiceAsPaidReactor;
import io.plutex.billing.invoice.usecase.port.out.inquiry.CheckInvoiceOrderExistenceByOrderIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetCreatedInvoiceIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry;
import io.plutex.billing.invoice.usecase.service.CreateInvoiceService;
import io.plutex.billing.invoice.usecase.service.CreateInvoiceWhenOrderCreated;
import io.plutex.billing.invoice.usecase.service.MarkInvoiceAsPaidWhenOrderPaidService;
import io.plutex.billing.invoice.usecase.service.PublishRecordChangedNotifierWhenInvoiceCreatedService;
import io.plutex.billing.invoice.usecase.service.PublishRecordChangedNotifierWhenInvoicePaidService;
import io.plutex.billing.invoice.usecase.service.UpdateInvoiceService;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.integration.rdb.api.TransactionRunner;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingInvoiceUseCaseConfig {
  @Bean
  public CreateInvoiceUseCase createInvoiceUseCase(
      Repository<Invoice, InvoiceId> invoiceRepository,
      CheckInvoiceOrderExistenceByOrderIdInquiry checkInvoiceOrderExistenceByOrderIdInquiry,
      GetCreatedInvoiceIdInquiry getCreatedInvoiceIdInquiry,
      TransactionRunner transactionRunner) {
    return new CreateInvoiceService(
        invoiceRepository,
        checkInvoiceOrderExistenceByOrderIdInquiry,
        getCreatedInvoiceIdInquiry,
        transactionRunner);
  }

  @Bean
  public UpdateInvoiceUseCase updateInvoiceUseCase(
      Repository<Invoice, InvoiceId> invoiceRepository,
      GetInvoiceIdByOrderIdInquiry getInvoiceIdByOrderIdInquiry) {
    return new UpdateInvoiceService(invoiceRepository, getInvoiceIdByOrderIdInquiry);
  }

  @Bean
  public WhenOrderCreatedCreateInvoiceReactor whenOrderCreatedCreateInvoiceReactor(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper,
      CreateInvoiceUseCase createInvoiceUseCase) {
    return new CreateInvoiceWhenOrderCreated(domainEventMapper, createInvoiceUseCase);
  }

  @Bean
  public WhenOrderPaidMarkInvoiceAsPaidReactor whenOrderPaidMarkInvoiceAsPaidReactor(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper,
      UpdateInvoiceUseCase updateInvoiceUseCase) {
    return new MarkInvoiceAsPaidWhenOrderPaidService(domainEventMapper, updateInvoiceUseCase);
  }

  @Bean
  public WhenInvoiceCreatedPublishRecordChangedNotifier
      whenInvoiceCreatedPublishRecordChangedNotifier(
          @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
              DomainEventMapper domainEventMapper,
          ExternalDomainEventPublisher<ExternalDomainEvent> domainEventPublisher) {
    return new PublishRecordChangedNotifierWhenInvoiceCreatedService(
        domainEventMapper, domainEventPublisher);
  }

  @Bean
  public WhenInvoicePaidPublishRecordChangedNotifier whenInvoicePaidPublishRecordChangedNotifier(
      @Qualifier(BillingDomainEventMapperConfig.DOMAIN_EVENT_MAPPER_BEAN_NAME)
          DomainEventMapper domainEventMapper,
      ExternalDomainEventPublisher<ExternalDomainEvent> domainEventPublisher) {
    return new PublishRecordChangedNotifierWhenInvoicePaidService(
        domainEventMapper, domainEventPublisher);
  }
}
