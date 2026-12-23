package io.plutex.billing.invoice.io.config;

import io.plutex.billing.invoice.adapter.out.persistence.inquiry.GetCreatedInvoiceIdInquiryAdapter;
import io.plutex.billing.invoice.adapter.out.persistence.inquiry.GetInvoiceIdByOrderIdInquiryAdapter;
import io.plutex.billing.invoice.adapter.out.persistence.jpa.InvoiceJpaRepository;
import io.plutex.billing.invoice.usecase.port.out.inquiry.CheckInvoiceOrderExistenceByOrderIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetCreatedInvoiceIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry;
import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.integration.rdb.api.CreatedSerialIdHolder;
import java.util.Objects;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BillingInvoiceOutboundAdapterConfig {
  @Bean
  public CheckInvoiceOrderExistenceByOrderIdInquiry checkInvoiceOrderExistenceByOrderIdInquiry(
      OrderJpaRepository orderJpaRepository) {
    return input ->
        Objects.nonNull(input.getOrderId()) && orderJpaRepository.existsById(input.getOrderId());
  }

  @Bean
  public GetCreatedInvoiceIdInquiry getCreatedInvoiceIdInquiry(
      CreatedSerialIdHolder createdSerialIdHolder) {
    return new GetCreatedInvoiceIdInquiryAdapter(createdSerialIdHolder);
  }

  @Bean
  public GetInvoiceIdByOrderIdInquiry getInvoiceIdByOrderIdInquiry(
      InvoiceJpaRepository invoiceJpaRepository) {
    return new GetInvoiceIdByOrderIdInquiryAdapter(invoiceJpaRepository);
  }
}
