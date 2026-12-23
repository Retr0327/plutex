package io.plutex.billing.invoice.usecase.service;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.usecase.port.InvoiceStatusCode;
import io.plutex.billing.invoice.usecase.port.in.InvoiceUseCaseErrorCode;
import io.plutex.billing.invoice.usecase.port.in.UpdateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetInvoiceIdByOrderIdInquiry;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import java.util.Objects;
import java.util.Optional;

public class UpdateInvoiceService implements UpdateInvoiceUseCase {
  private final Repository<Invoice, InvoiceId> invoiceRepository;
  private final GetInvoiceIdByOrderIdInquiry getInvoiceIdByOrderIdInquiry;

  public UpdateInvoiceService(
      Repository<Invoice, InvoiceId> invoiceRepository,
      GetInvoiceIdByOrderIdInquiry getInvoiceIdByOrderIdInquiry) {
    this.invoiceRepository = Objects.requireNonNull(invoiceRepository);
    this.getInvoiceIdByOrderIdInquiry = Objects.requireNonNull(getInvoiceIdByOrderIdInquiry);
  }

  @Override
  public UpdateInvoiceOutput execute(UpdateInvoiceInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("orderId", input.getOrderId());
    Contract.requireNotNull("status", input.getStatus());

    UpdateInvoiceOutput output = UpdateInvoiceOutput.create();
    var inquiryInput = new GetInvoiceIdByOrderIdInquiry.GetInvoiceIdByOrderIdInquiryInput();

    try {
      Optional<Long> invoiceIdResult =
          getInvoiceIdByOrderIdInquiry.query(inquiryInput.setOrderId(input.getOrderId()));
      if (invoiceIdResult.isEmpty()) {
        return output.fail().setErrorCode(InvoiceUseCaseErrorCode.INVOICE_NOT_FOUND);
      }

      InvoiceId invoiceId = InvoiceId.valueOf(invoiceIdResult.get());
      Optional<Invoice> invoiceResult = invoiceRepository.findById(invoiceId);
      if (invoiceResult.isEmpty()) {
        return output.fail().setErrorCode(InvoiceUseCaseErrorCode.INVOICE_NOT_FOUND);
      }

      Invoice invoice = invoiceResult.get();
      if (input.getStatus() == InvoiceStatusCode.PAID && !invoice.isPaid()) {
        invoice.paid();
        invoiceRepository.save(invoice);
      } else {
        return output.ignore();
      }
      return output.setId(invoice.getId().toString()).succeed();
    } catch (RuntimeException e) {
      throw new UseCaseFailureException(e);
    }
  }
}
