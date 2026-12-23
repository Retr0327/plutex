package io.plutex.billing.order.adapter.in.messaging.internal;

import io.plutex.billing.order.entity.OrderEvents;
import io.plutex.billing.order.usecase.port.in.WhenOrderCreatedPublishRecordChangedNotifier;
import io.plutex.billing.order.usecase.port.in.WhenOrderPaidPublishRecordChangedNotifier;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.message.controller.adapter.in.MessageController;
import io.plutex.core.message.controller.adapter.in.MessageControllerException;
import java.util.Objects;

public class PublishRecordChangedToAuditBcMessageController
    implements MessageController<DomainEventData> {
  private final DomainEventMapper domainEventMapper;
  private final WhenOrderCreatedPublishRecordChangedNotifier
      whenOrderCreatedPublishRecordChangedNotifier;
  private final WhenOrderPaidPublishRecordChangedNotifier whenOrderPaidPublishRecordChangedNotifier;

  public PublishRecordChangedToAuditBcMessageController(
      DomainEventMapper domainEventMapper,
      WhenOrderCreatedPublishRecordChangedNotifier whenOrderCreatedPublishRecordChangedNotifier,
      WhenOrderPaidPublishRecordChangedNotifier whenOrderPaidPublishRecordChangedNotifier) {
    this.domainEventMapper = Objects.requireNonNull(domainEventMapper);
    this.whenOrderCreatedPublishRecordChangedNotifier =
        Objects.requireNonNull(whenOrderCreatedPublishRecordChangedNotifier);
    this.whenOrderPaidPublishRecordChangedNotifier =
        Objects.requireNonNull(whenOrderPaidPublishRecordChangedNotifier);
  }

  @Override
  public void execute(DomainEventData message) {
    try {
      var input = DomainEventDataInput.create().setEvent(message);
      if (domainEventMapper.typeOf(OrderEvents.OrderCreated.class).equals(message.eventType())) {
        whenOrderCreatedPublishRecordChangedNotifier.execute(input);
        return;
      }

      if (domainEventMapper.typeOf(OrderEvents.OrderPaid.class).equals(message.eventType())) {
        whenOrderPaidPublishRecordChangedNotifier.execute(input);
      }
    } catch (Exception e) {
      throw new MessageControllerException(e);
    }
  }
}
