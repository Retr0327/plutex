package io.plutex.billing.invoice.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.query.Notifier;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;

public interface WhenInvoiceCreatedPublishRecordChangedNotifier
    extends Notifier<DomainEventDataInput> {
  final class WhenInvoiceCreatedPublishRecordChangedNotifierOutput
      extends DefaultOutput<
          WhenInvoiceCreatedPublishRecordChangedNotifierOutput, InvoiceUseCaseErrorCode> {
    public static WhenInvoiceCreatedPublishRecordChangedNotifierOutput create() {
      return new WhenInvoiceCreatedPublishRecordChangedNotifierOutput();
    }
  }
}
