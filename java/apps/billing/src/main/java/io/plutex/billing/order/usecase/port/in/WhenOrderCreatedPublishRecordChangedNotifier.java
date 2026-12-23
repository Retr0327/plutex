package io.plutex.billing.order.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.query.Notifier;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;

public interface WhenOrderCreatedPublishRecordChangedNotifier
    extends Notifier<DomainEventDataInput> {
  final class WhenOrderCreatedPublishRecordChangedNotifierOutput
      extends DefaultOutput<
          WhenOrderCreatedPublishRecordChangedNotifierOutput, OrderUseCaseErrorCode> {
    public static WhenOrderCreatedPublishRecordChangedNotifierOutput create() {
      return new WhenOrderCreatedPublishRecordChangedNotifierOutput();
    }
  }
}
