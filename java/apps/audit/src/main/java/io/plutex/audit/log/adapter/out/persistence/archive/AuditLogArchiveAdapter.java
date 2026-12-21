package io.plutex.audit.log.adapter.out.persistence.archive;

import io.plutex.audit.log.adapter.out.persistence.jpa.AuditLogJpaRepository;
import io.plutex.audit.log.entity.query.AuditLog;
import io.plutex.audit.log.usecase.port.AuditLogReadModelMapper;
import io.plutex.audit.log.usecase.port.out.AuditLogData;
import io.plutex.core.ddd.cqrs.usecase.query.Archive;
import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public class AuditLogArchiveAdapter implements Archive<AuditLog, Long> {
  private final AuditLogJpaRepository auditLogJpaRepository;

  public AuditLogArchiveAdapter(AuditLogJpaRepository auditLogJpaRepository) {
    this.auditLogJpaRepository = Objects.requireNonNull(auditLogJpaRepository);
  }

  @Override
  public Optional<AuditLog> findById(Long id) {
    if (Objects.isNull(id)) {
      return Optional.empty();
    }
    return auditLogJpaRepository.findById(id).map(AuditLogReadModelMapper::toReadModel);
  }

  @Override
  @Transactional
  public void save(AuditLog auditLogReadModel) {
    AuditLogData auditLogData = AuditLogReadModelMapper.toData(auditLogReadModel);
    AuditLogData saved = auditLogJpaRepository.save(auditLogData);
    auditLogReadModel.setId(saved.getId());
  }

  @Override
  @Transactional
  public void delete(AuditLog auditLogReadModel) {
    auditLogJpaRepository.deleteById(auditLogReadModel.getId());
  }
}
