package io.plutex.audit.log.usecase.port;

import io.plutex.audit.log.entity.query.AuditLog;
import io.plutex.audit.log.entity.query.FieldChange;
import io.plutex.audit.log.entity.query.Table;
import io.plutex.audit.log.usecase.port.out.AuditLogData;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class AuditLogReadModelMapper {
  private AuditLogReadModelMapper() {}

  public static AuditLog toReadModel(AuditLogData auditLogData) {
    Objects.requireNonNull(auditLogData);

    var table = new Table(auditLogData.getTableId(), auditLogData.getTableName());
    var fieldChange =
        new FieldChange(auditLogData.getOldFieldValue(), auditLogData.getNewFieldValue());
    return new AuditLog()
        .setId(auditLogData.getId())
        .setTable(table)
        .setAction(auditLogData.getAction())
        .setFieldChange(fieldChange)
        .setChangedBy(auditLogData.getChangedBy())
        .setCreatedAt(Instant.ofEpochMilli(auditLogData.getCreatedAt()));
  }

  public static List<AuditLog> toReadModelList(List<AuditLogData> auditLogDataList) {
    Objects.requireNonNull(auditLogDataList);

    return auditLogDataList.stream().map(AuditLogReadModelMapper::toReadModel).toList();
  }

  public static AuditLogData toData(AuditLog auditLog) {
    Objects.requireNonNull(auditLog);

    AuditLogData auditLogData = new AuditLogData();
    if (auditLog.isPersisted()) {
      auditLogData.setId(auditLog.getId());
    }

    var table = auditLog.getTable();
    var change = auditLog.getFieldChange();
    return auditLogData
        .setTableId(table.id())
        .setTableName(table.name())
        .setAction(auditLog.getAction())
        .setOldFieldValue(change.oldValue())
        .setNewFieldValue(change.newValue())
        .setChangedBy(auditLog.getChangedBy())
        .setCreatedAt(auditLog.getCreatedAt().toEpochMilli());
  }
}
