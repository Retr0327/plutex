package io.plutex.billing.invoice.adapter.out.persistence.inquiry;

import io.plutex.billing.invoice.usecase.port.out.InvoiceData;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetCreatedInvoiceIdInquiry;
import io.plutex.core.ddd.cqrs.usecase.command.InquiryInput;
import io.plutex.integration.rdb.api.CreatedSerialIdHolder;
import java.util.Objects;

public class GetCreatedInvoiceIdInquiryAdapter implements GetCreatedInvoiceIdInquiry {
  private final CreatedSerialIdHolder createdSerialIdHolder;

  public GetCreatedInvoiceIdInquiryAdapter(CreatedSerialIdHolder createdSerialIdHolder) {
    this.createdSerialIdHolder = Objects.requireNonNull(createdSerialIdHolder);
  }

  @Override
  public Long query(InquiryInput.NullInput input) {
    return createdSerialIdHolder
        .get(InvoiceData.class)
        .orElseThrow(
            () -> new IllegalStateException("No invoice was created in the current transaction"));
  }
}
