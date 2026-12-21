package io.plutex.audit.log.usecase.port.in;

import io.plutex.audit.log.usecase.port.AuditLogDto;
import io.plutex.core.ddd.cqrs.usecase.query.Query;
import io.plutex.core.ddd.usecase.port.in.interactor.DefaultOutput;
import io.plutex.core.ddd.usecase.port.in.interactor.Input;
import java.util.List;

public interface GetAuditLogListUseCase
    extends Query<
        GetAuditLogListUseCase.GetAuditLogListInput, GetAuditLogListUseCase.GetAuditLogListOutput> {
  class GetAuditLogListInput implements Input {
    private int page;
    private int size;

    public int getPage() {
      return page;
    }

    public int getSize() {
      return size;
    }

    public GetAuditLogListInput setPage(int page) {
      this.page = page;
      return this;
    }

    public GetAuditLogListInput setSize(int size) {
      this.size = size;
      return this;
    }
  }

  class GetAuditLogListOutput
      extends DefaultOutput<GetAuditLogListOutput, AuditLogUseCaseErrorCode> {
    private long total;
    private List<AuditLogDto> dto;

    public static GetAuditLogListOutput create() {
      return new GetAuditLogListOutput();
    }

    public long getTotal() {
      return total;
    }

    public List<AuditLogDto> getDto() {
      return dto;
    }

    public GetAuditLogListOutput setTotal(long total) {
      this.total = total;
      return this;
    }

    public GetAuditLogListOutput setDto(List<AuditLogDto> dto) {
      this.dto = dto;
      return this;
    }
  }
}
