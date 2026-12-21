package io.plutex.audit.log.usecase.port.in;

import io.plutex.core.ddd.cqrs.usecase.query.Materializer;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;

public interface MaterializeAuditLogUseCase
    extends Materializer<
        DomainEventDataInput, MaterializeAuditLogUseCase.MaterializeAuditLogOutput> {
  class MaterializeAuditLogOutput
      extends DefaultOutput<MaterializeAuditLogOutput, AuditLogUseCaseErrorCode> {
    public static MaterializeAuditLogOutput create() {
      return new MaterializeAuditLogOutput();
    }
  }
}
