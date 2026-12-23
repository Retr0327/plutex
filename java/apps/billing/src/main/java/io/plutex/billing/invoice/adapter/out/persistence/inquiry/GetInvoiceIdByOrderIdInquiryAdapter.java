package io.plutex.billing.invoice.adapter.out.persistence.inquiry;

import io.plutex.billing.invoice.adapter.out.persistence.jpa.InvoiceJpaRepository;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry;
import java.util.Objects;
import java.util.Optional;

public class GetInvoiceIdByOrderIdInquiryAdapter implements GetInvoiceIdByOrderIdInquiry {
  private final InvoiceJpaRepository invoiceJpaRepository;

  public GetInvoiceIdByOrderIdInquiryAdapter(InvoiceJpaRepository invoiceJpaRepository) {
    this.invoiceJpaRepository = Objects.requireNonNull(invoiceJpaRepository);
  }

  @Override
  public Optional<Long> query(GetInvoiceIdByOrderIdInquiryInput input) {
    return Objects.isNull(input.getOrderId())
        ? Optional.empty()
        : invoiceJpaRepository.findIdByOrderId(input.getOrderId());
  }
}
