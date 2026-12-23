package io.plutex.billing.invoice.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.query.Notifier;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;

public interface WhenInvoicePaidPublishRecordChangedNotifier
    extends Notifier<DomainEventDataInput> {
  final class WhenInvoicePaidPublishRecordChangedNotifierOutput
      extends DefaultOutput<
          WhenInvoicePaidPublishRecordChangedNotifierOutput, InvoiceUseCaseErrorCode> {
    public static WhenInvoicePaidPublishRecordChangedNotifierOutput create() {
      return new WhenInvoicePaidPublishRecordChangedNotifierOutput();
    }
  }
}
