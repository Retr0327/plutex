package io.plutex.audit.log.usecase.port;

import io.plutex.audit.log.usecase.port.out.AuditLogData;

public record AuditLogDto(
    long id,
    String tableId,
    String tableName,
    String action,
    String oldFieldValue,
    String newFieldValue,
    String changedBy,
    long createdAt) {
  public static AuditLogDto from(AuditLogData data) {
    return new AuditLogDto(
        data.getId(),
        data.getTableId(),
        data.getTableName(),
        data.getAction(),
        data.getOldFieldValue(),
        data.getNewFieldValue(),
        data.getChangedBy(),
        data.getCreatedAt());
  }
}
