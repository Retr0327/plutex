package io.plutex.audit.log.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.plutex.audit.common.adapter.in.rest.AuditApiPaths;
import io.plutex.audit.log.usecase.port.in.GetAuditLogListUseCase;
import io.plutex.audit.log.usecase.port.in.GetAuditLogListUseCase.GetAuditLogListInput;
import io.plutex.integration.contract.api.rest.ApiError;
import io.plutex.integration.contract.api.rest.CommonApiErrorCode;
import java.util.List;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GetAuditLogListController {
  private final GetAuditLogListUseCase getAuditLogListUseCase;

  public GetAuditLogListController(GetAuditLogListUseCase getAuditLogListUseCase) {
    this.getAuditLogListUseCase = Objects.requireNonNull(getAuditLogListUseCase);
  }

  @GetMapping(
      path = AuditApiPaths.Logs.LIST,
      params = {"!offset", "!limit"},
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<?> list(@ModelAttribute GetAuditLogListQuery query) {
    try {
      var input = new GetAuditLogListInput();
      var output =
          getAuditLogListUseCase.execute(input.setPage(query.page()).setSize(query.size()));
      if (output.isFailure()) {
        CommonApiErrorCode code = CommonApiErrorCode.VALIDATION_FAILED;
        return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
      }

      var dto = GetAuditLogListPresenter.present(output.getDto(), output.getTotal());
      return ResponseEntity.ok(dto);
    } catch (RuntimeException e) {
      CommonApiErrorCode code = CommonApiErrorCode.INTERNAL_SERVER_ERROR;
      return ResponseEntity.status(code.httpStatus()).body(ApiError.create(code));
    }
  }

  public record GetAuditLogListQuery(Integer page, Integer size) {
    public GetAuditLogListQuery {
      page = Objects.isNull(page) ? 0 : page;
      size = Objects.isNull(size) ? 100 : size;
    }
  }

  public record GetAuditLogListResponse(List<AuditLogResponse> auditLogs, long total) {
    public record AuditLogResponse(
        Long id,
        String tableId,
        String tableName,
        String action,
        @JsonRawValue String oldFieldValue,
        @JsonRawValue String newFieldValue,
        String changedBy,
        Long createdAt) {}
  }
}
