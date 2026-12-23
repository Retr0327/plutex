package io.plutex.billing.invoice.usecase.port.in;

import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.Reactor;

public interface WhenOrderPaidMarkInvoiceAsPaidReactor extends Reactor<DomainEventDataInput> {
  final class WhenOrderPaidMarkInvoiceAsPaidReactorOutput
      extends DefaultOutput<WhenOrderPaidMarkInvoiceAsPaidReactorOutput, InvoiceUseCaseErrorCode> {
    public static WhenOrderPaidMarkInvoiceAsPaidReactorOutput create() {
      return new WhenOrderPaidMarkInvoiceAsPaidReactorOutput();
    }
  }
}
