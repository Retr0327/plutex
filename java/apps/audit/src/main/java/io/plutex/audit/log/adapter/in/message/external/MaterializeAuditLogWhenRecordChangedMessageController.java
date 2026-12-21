package io.plutex.audit.log.adapter.in.message.external;

import io.plutex.audit.log.usecase.port.in.MaterializeAuditLogUseCase;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.util.Objects;

public class MaterializeAuditLogWhenRecordChangedMessageController
    implements MessageController<DomainEventData> {
  private final MaterializeAuditLogUseCase materializeAuditLogUseCase;

  public MaterializeAuditLogWhenRecordChangedMessageController(
      MaterializeAuditLogUseCase materializeAuditLogUseCase) {
    this.materializeAuditLogUseCase = Objects.requireNonNull(materializeAuditLogUseCase);
  }

  @Override
  public void execute(DomainEventData message) {
    DomainEventDataInput input = DomainEventDataInput.create().setEvent(message);
    materializeAuditLogUseCase.execute(input);
  }
}
