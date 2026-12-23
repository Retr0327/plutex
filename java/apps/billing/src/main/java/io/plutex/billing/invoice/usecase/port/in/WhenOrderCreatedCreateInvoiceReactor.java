package io.plutex.billing.invoice.usecase.port.in;

import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.Reactor;

public interface WhenOrderCreatedCreateInvoiceReactor extends Reactor<DomainEventDataInput> {
  final class WhenOrderCreatedCreateInvoiceReactorOutput
      extends DefaultOutput<WhenOrderCreatedCreateInvoiceReactorOutput, InvoiceUseCaseErrorCode> {
    public static WhenOrderCreatedCreateInvoiceReactorOutput create() {
      return new WhenOrderCreatedCreateInvoiceReactorOutput();
    }
  }
}
