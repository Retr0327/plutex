package io.plutex.billing.invoice.usecase.port.out.inquiry;

import io.plutex.core.ddd.cqrs.usecase.command.Inquiry;
import io.plutex.core.ddd.cqrs.usecase.command.InquiryInput;

public interface CheckInvoiceOrderExistenceByOrderIdInquiry
    extends Inquiry<
        CheckInvoiceOrderExistenceByOrderIdInquiry.CheckInvoiceOrderExistenceByOrderIdInquiryInput,
        Boolean> {
  class CheckInvoiceOrderExistenceByOrderIdInquiryInput implements InquiryInput {
    private String orderId;

    public String getOrderId() {
      return orderId;
    }

    public CheckInvoiceOrderExistenceByOrderIdInquiryInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }
  }
}
