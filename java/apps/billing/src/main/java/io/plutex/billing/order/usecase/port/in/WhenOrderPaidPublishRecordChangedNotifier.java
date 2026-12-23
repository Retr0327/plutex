package io.plutex.billing.order.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.query.Notifier;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;

public interface WhenOrderPaidPublishRecordChangedNotifier extends Notifier<DomainEventDataInput> {
  final class WhenOrderPaidPublishRecordChangedNotifierOutput
      extends DefaultOutput<
          WhenOrderPaidPublishRecordChangedNotifierOutput, OrderUseCaseErrorCode> {
    public static WhenOrderPaidPublishRecordChangedNotifierOutput create() {
      return new WhenOrderPaidPublishRecordChangedNotifierOutput();
    }
  }
}
