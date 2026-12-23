package io.plutex.billing.invoice.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.command.Command;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;

public interface CreateInvoiceUseCase
    extends Command<
        CreateInvoiceUseCase.CreateInvoiceInput, CreateInvoiceUseCase.CreateInvoiceOutput> {
  class CreateInvoiceInput implements Input {
    private String orderId;
    private int totalAmount;

    public String getOrderId() {
      return orderId;
    }

    public int getTotalAmount() {
      return totalAmount;
    }

    public CreateInvoiceInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }

    public CreateInvoiceInput setTotalAmount(int totalAmount) {
      this.totalAmount = totalAmount;
      return this;
    }
  }

  class CreateInvoiceOutput extends DefaultOutput<CreateInvoiceOutput, InvoiceUseCaseErrorCode> {
    public static CreateInvoiceOutput create() {
      return new CreateInvoiceOutput();
    }
  }
}
