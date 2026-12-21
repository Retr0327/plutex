package io.plutex.audit.log.adapter.out.persistence.jpa;

import io.plutex.audit.log.usecase.port.out.AuditLogData;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface AuditLogJpaRepository extends JpaRepository<AuditLogData, Long> {
  @Transactional(readOnly = true)
  Page<AuditLogData> findAll(Pageable pageable);

  @Transactional(readOnly = true)
  Optional<AuditLogData> findById(Long id);
}
