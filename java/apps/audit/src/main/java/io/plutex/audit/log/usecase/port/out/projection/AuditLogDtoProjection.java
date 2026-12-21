package io.plutex.audit.log.usecase.port.out.projection;

import io.plutex.audit.log.usecase.port.AuditLogDto;
import io.plutex.core.ddd.cqrs.usecase.query.Projection;
import io.plutex.core.ddd.cqrs.usecase.query.ProjectionInput;
import java.util.List;
import java.util.Optional;

public interface AuditLogDtoProjection
    extends Projection<AuditLogDtoProjection.AuditLogDtoProjectionInput, Optional<AuditLogDto>> {

  AuditLogPage<AuditLogDto> queryPage(int page, int size, SortBy sortBy);

  final class AuditLogDtoProjectionInput implements ProjectionInput {
    private long auditLogId;

    public long getAuditLogId() {
      return auditLogId;
    }

    public AuditLogDtoProjectionInput setAuditLogId(long auditLogId) {
      this.auditLogId = auditLogId;
      return this;
    }
  }

  enum SortBy {
    CREATED_AT
  }

  record AuditLogPage<T>(List<T> content, int page, int size, long total) {}
}
