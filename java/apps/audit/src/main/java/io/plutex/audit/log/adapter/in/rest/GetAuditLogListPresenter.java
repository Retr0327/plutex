package io.plutex.audit.log.adapter.in.rest;

import io.plutex.audit.log.adapter.in.rest.GetAuditLogListController.GetAuditLogListResponse;
import io.plutex.audit.log.adapter.in.rest.GetAuditLogListController.GetAuditLogListResponse.AuditLogResponse;
import io.plutex.audit.log.usecase.port.AuditLogDto;
import java.util.List;

public final class GetAuditLogListPresenter {
  private GetAuditLogListPresenter() {}

  public static GetAuditLogListResponse present(List<AuditLogDto> auditLogReadModels, long total) {
    List<AuditLogResponse> auditLogs =
        auditLogReadModels.stream()
            .map(
                log ->
                    new AuditLogResponse(
                        log.id(),
                        log.tableId(),
                        log.tableName(),
                        log.action(),
                        log.oldFieldValue(),
                        log.newFieldValue(),
                        log.changedBy(),
                        log.createdAt()))
            .toList();
    return new GetAuditLogListController.GetAuditLogListResponse(auditLogs, total);
  }
}
