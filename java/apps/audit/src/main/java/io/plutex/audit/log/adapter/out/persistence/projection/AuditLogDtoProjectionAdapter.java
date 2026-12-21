package io.plutex.audit.log.adapter.out.persistence.projection;

import io.plutex.audit.log.adapter.out.persistence.jpa.AuditLogJpaRepository;
import io.plutex.audit.log.usecase.port.AuditLogDto;
import io.plutex.audit.log.usecase.port.out.AuditLogData;
import io.plutex.audit.log.usecase.port.out.projection.AuditLogDtoProjection;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public class AuditLogDtoProjectionAdapter implements AuditLogDtoProjection {
  private final AuditLogJpaRepository auditLogJpaRepository;

  public AuditLogDtoProjectionAdapter(AuditLogJpaRepository auditLogJpaRepository) {
    this.auditLogJpaRepository = Objects.requireNonNull(auditLogJpaRepository);
  }

  @Override
  public Optional<AuditLogDto> query(AuditLogDtoProjectionInput input) {
    return auditLogJpaRepository.findById(input.getAuditLogId()).map(AuditLogDto::from);
  }

  @Override
  public AuditLogPage<AuditLogDto> queryPage(int page, int size, SortBy sortBy) {
    String sortProperty =
        switch (sortBy) {
          case CREATED_AT -> "createdAt";
        };
    PageRequest pageRequest =
        PageRequest.of(page, size, Sort.by(Sort.Order.desc(sortProperty), Sort.Order.desc("id")));

    Page<AuditLogData> auditLogList = auditLogJpaRepository.findAll(pageRequest);
    return new AuditLogPage<>(
        auditLogList.getContent().stream().map(AuditLogDto::from).toList(),
        page,
        size,
        auditLogList.getTotalElements());
  }
}
