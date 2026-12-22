package io.plutex.audit.log.usecase.service;

import io.plutex.audit.log.entity.query.AuditLog;
import io.plutex.audit.log.entity.query.AuditLogProjector;
import io.plutex.audit.log.usecase.port.in.MaterializeAuditLogUseCase;
import io.plutex.core.dbc.Contract;
import io.plutex.core.ddd.cqrs.usecase.query.Archive;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.integration.contract.api.externalevent.domain.audit.ExternalAuditLogEvents.RecordChanged;
import java.util.Objects;

public class MaterializeAuditLogService implements MaterializeAuditLogUseCase {
  private final Archive<AuditLog, Long> auditLogArchive;
  private final AuditLogProjector auditLogProjector;
  private final ExternalDomainEventMapper externalDomainEventMapper;

  public MaterializeAuditLogService(
      Archive<AuditLog, Long> auditLogArchive,
      AuditLogProjector auditLogProjector,
      ExternalDomainEventMapper externalDomainEventMapper) {
    this.auditLogArchive = Objects.requireNonNull(auditLogArchive);
    this.auditLogProjector = Objects.requireNonNull(auditLogProjector);
    this.externalDomainEventMapper = Objects.requireNonNull(externalDomainEventMapper);
  }

  @Override
  public MaterializeAuditLogOutput execute(DomainEventDataInput input) {
    Contract.requireNotNull("input", input);
    Contract.requireNotNull("event", input.getEvent());

    var output = MaterializeAuditLogOutput.create();
    DomainEventData domainEventData = input.getEvent();
    try {
      if (!externalDomainEventMapper
          .typeOf(RecordChanged.class)
          .equals(domainEventData.eventType())) {
        return output.ignore();
      }

      RecordChanged event =
          externalDomainEventMapper.toDomain(domainEventData, RecordChanged.class);
      AuditLog projected =
          auditLogProjector.project(
              new AuditLogProjector.Source(
                  event.tableName(),
                  event.tableId(),
                  event.action().name(),
                  event.previousSnapshot(),
                  event.snapshot(),
                  event.changedBy(),
                  event.occurredOn()));

      auditLogArchive.save(projected);
      return output.setId(projected.getId().toString()).succeed();
    } catch (Exception e) {
      throw new UseCaseFailureException(e);
    }
  }
}
