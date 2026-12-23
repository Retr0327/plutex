package io.plutex.billing.invoice.usecase.service;

import io.plutex.billing.invoice.entity.Invoice;
import io.plutex.billing.invoice.entity.InvoiceId;
import io.plutex.billing.invoice.usecase.port.in.CreateInvoiceUseCase;
import io.plutex.billing.invoice.usecase.port.in.InvoiceUseCaseErrorCode;
import io.plutex.billing.invoice.usecase.port.out.inquiry.CheckInvoiceOrderExistenceByOrderIdInquiry;
import io.plutex.billing.invoice.usecase.port.out.inquiry.GetCreatedInvoiceIdInquiry;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.cqrs.usecase.command.InquiryInput;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.out.repository.Repository;
import io.plutex.integration.rdb.api.TransactionRunner;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class CreateInvoiceService implements CreateInvoiceUseCase {
  private final Repository<Invoice, InvoiceId> invoiceRepository;
  private final CheckInvoiceOrderExistenceByOrderIdInquiry
      checkInvoiceOrderExistenceByOrderIdInquiry;
  private final GetCreatedInvoiceIdInquiry getCreatedInvoiceIdInquiry;
  private final TransactionRunner transactionRunner;

  public CreateInvoiceService(
      Repository<Invoice, InvoiceId> invoiceRepository,
      CheckInvoiceOrderExistenceByOrderIdInquiry checkInvoiceOrderExistenceByOrderIdInquiry,
      GetCreatedInvoiceIdInquiry getCreatedInvoiceIdInquiry,
      TransactionRunner transactionRunner) {
    this.invoiceRepository = Objects.requireNonNull(invoiceRepository);
    this.checkInvoiceOrderExistenceByOrderIdInquiry =
        Objects.requireNonNull(checkInvoiceOrderExistenceByOrderIdInquiry);
    this.getCreatedInvoiceIdInquiry = Objects.requireNonNull(getCreatedInvoiceIdInquiry);
    this.transactionRunner = Objects.requireNonNull(transactionRunner);
  }

  @Override
  public CreateInvoiceOutput execute(CreateInvoiceInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("orderId", input.getOrderId());

    CreateInvoiceOutput output = CreateInvoiceOutput.create();

    try {
      String orderId = input.getOrderId();
      boolean orderExists =
          checkInvoiceOrderExistenceByOrderIdInquiry.query(
              new CheckInvoiceOrderExistenceByOrderIdInquiry
                      .CheckInvoiceOrderExistenceByOrderIdInquiryInput()
                  .setOrderId(orderId));
      if (!orderExists) {
        return output
            .setErrorCode(InvoiceUseCaseErrorCode.ORDER_NOT_FOUND)
            .setMessage("Order not found [orderId=" + orderId + "]")
            .fail();
      }

      String invoiceNumber = "INV-" + UUID.randomUUID();
      BigDecimal totalAmount = BigDecimal.valueOf(input.getTotalAmount());
      Invoice invoice = Invoice.create(new Invoice.CreateArgs(orderId, invoiceNumber, totalAmount));

      Long invoiceId =
          transactionRunner.run(
              () -> {
                invoiceRepository.save(invoice);
                return getCreatedInvoiceIdInquiry.query(InquiryInput.ofNull());
              });
      return output.setId(invoiceId.toString()).succeed();
    } catch (Exception e) {
      throw new UseCaseFailureException(e);
    }
  }
}
