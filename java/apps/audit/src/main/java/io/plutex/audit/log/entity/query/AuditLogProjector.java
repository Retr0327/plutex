package io.plutex.audit.log.entity.query;

import io.plutex.core.ddd.cqrs.entity.query.Projector;
import java.time.Instant;

public final class AuditLogProjector implements Projector<AuditLogProjector.Source, AuditLog> {
  public record Source(
      String tableName,
      String tableId,
      String action,
      String previousSnapshot,
      String snapshot,
      String changedBy,
      Instant occurredOn) {}

  @Override
  public AuditLog project(Source input) {
    Table table = new Table(input.tableId(), input.tableName());
    FieldChange fieldChange = new FieldChange(input.previousSnapshot(), input.snapshot());
    var auditLog = new AuditLog();
    return auditLog
        .setTable(table)
        .setAction(input.action())
        .setFieldChange(fieldChange)
        .setChangedBy(input.changedBy())
        .setCreatedAt(input.occurredOn());
  }
}
