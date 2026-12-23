package io.plutex.audit.log.adapter.in.message.external;

import io.plutex.audit.log.usecase.port.in.WhenRecordChangedAppendAuditLogMaterializer;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.controller.adapter.in.MessageController;
import io.plutex.core.message.controller.adapter.in.MessageControllerException;
import java.util.Objects;

public class ProcessRecordChangedMessageController implements MessageController<DomainEventData> {
  private final WhenRecordChangedAppendAuditLogMaterializer materializer;

  public ProcessRecordChangedMessageController(
      WhenRecordChangedAppendAuditLogMaterializer materializer) {
    this.materializer = Objects.requireNonNull(materializer);
  }

  @Override
  public void execute(DomainEventData message) {
    try {
      DomainEventDataInput input = DomainEventDataInput.create().setEvent(message);
      materializer.execute(input);
    } catch (Exception e) {
      throw new MessageControllerException(e);
    }
  }
}
