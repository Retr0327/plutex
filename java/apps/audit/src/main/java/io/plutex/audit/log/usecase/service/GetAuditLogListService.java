package io.plutex.audit.log.usecase.service;

import io.plutex.audit.log.usecase.port.AuditLogDto;
import io.plutex.audit.log.usecase.port.in.AuditLogUseCaseErrorCode;
import io.plutex.audit.log.usecase.port.in.GetAuditLogListUseCase;
import io.plutex.audit.log.usecase.port.out.projection.AuditLogDtoProjection;
import io.plutex.audit.log.usecase.port.out.projection.AuditLogDtoProjection.AuditLogPage;
import io.plutex.core.dbc.Contract;
import java.util.Objects;

public class GetAuditLogListService implements GetAuditLogListUseCase {
  private final AuditLogDtoProjection auditLogDtoProjection;

  public GetAuditLogListService(AuditLogDtoProjection auditLogDtoProjection) {
    this.auditLogDtoProjection = Objects.requireNonNull(auditLogDtoProjection);
  }

  @Override
  public GetAuditLogListOutput execute(GetAuditLogListInput input) {
    Contract.requireNotNull("input", input);

    GetAuditLogListOutput output = GetAuditLogListOutput.create();
    long offset = (long) input.getPage() * input.getSize();
    if (input.getPage() < 0 || input.getSize() < 1 || offset > Integer.MAX_VALUE) {
      return output
          .fail()
          .setErrorCode(AuditLogUseCaseErrorCode.INVALID_PAGINATION)
          .setMessage("Invalid pagination (page < 0, size < 1, or offset > 2,147,483,647)");
    }

    AuditLogPage<AuditLogDto> projection =
        auditLogDtoProjection.queryPage(
            input.getPage(), input.getSize(), AuditLogDtoProjection.SortBy.CREATED_AT);
    return output.succeed().setDto(projection.content()).setTotal(projection.total());
  }
}
