package io.plutex.billing.invoice.usecase.port.in;

import io.plutex.billing.invoice.usecase.port.InvoiceStatusCode;
import io.plutex.core.ddd.cqrs.usecase.command.Command;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;

public interface UpdateInvoiceUseCase
    extends Command<
        UpdateInvoiceUseCase.UpdateInvoiceInput, UpdateInvoiceUseCase.UpdateInvoiceOutput> {
  class UpdateInvoiceInput implements Input {
    private String orderId;
    private InvoiceStatusCode status;

    public String getOrderId() {
      return orderId;
    }

    public InvoiceStatusCode getStatus() {
      return status;
    }

    public UpdateInvoiceInput setOrderId(String orderId) {
      this.orderId = orderId;
      return this;
    }

    public UpdateInvoiceInput setStatus(InvoiceStatusCode status) {
      this.status = status;
      return this;
    }
  }

  class UpdateInvoiceOutput extends DefaultOutput<UpdateInvoiceOutput, InvoiceUseCaseErrorCode> {
    public static UpdateInvoiceOutput create() {
      return new UpdateInvoiceOutput();
    }
  }
}
