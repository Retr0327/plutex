package io.plutex.billing.invoice.usecase.port.out.inquiry;

import io.plutex.core.ddd.cqrs.usecase.command.Inquiry;
import io.plutex.core.ddd.cqrs.usecase.command.InquiryInput;

public interface GetCreatedInvoiceIdInquiry extends Inquiry<InquiryInput.NullInput, Long> {}
