package io.plutex.billing.invoice.usecase.port.out.inquiry;

import io.plutex.core.ddd.cqrs.usecase.command.Inquiry;
import io.plutex.core.ddd.cqrs.usecase.command.InquiryInput;
import java.util.Optional;

public interface GetInvoiceIdByOrderIdInquiry
    extends Inquiry<
        GetInvoiceIdByOrderIdInquiry.GetInvoiceIdByOrderIdInquiryInput, Optional<Long>> {
  class GetInvoiceIdByOrderIdInquiryInput implements InquiryInput {
    private String orderId;

    public String getOrderId() {
      return orderId;
    }

    public GetInvoiceIdByOrderIdInquiryInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }
  }
}
