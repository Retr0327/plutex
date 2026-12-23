package io.plutex.audit.log.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.query.Materializer;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;

public interface WhenRecordChangedAppendAuditLogMaterializer
    extends Materializer<
        DomainEventDataInput,
        WhenRecordChangedAppendAuditLogMaterializer
            .WhenRecordChangedAppendAuditLogMaterializerOutput> {
  class WhenRecordChangedAppendAuditLogMaterializerOutput
      extends DefaultOutput<
          WhenRecordChangedAppendAuditLogMaterializerOutput, AuditLogUseCaseErrorCode> {
    public static WhenRecordChangedAppendAuditLogMaterializerOutput create() {
      return new WhenRecordChangedAppendAuditLogMaterializerOutput();
    }
  }
}
