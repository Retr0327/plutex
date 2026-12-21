package io.plutex.audit.log.io.config;

import io.plutex.audit.log.adapter.out.persistence.archive.AuditLogArchiveAdapter;
import io.plutex.audit.log.adapter.out.persistence.jpa.AuditLogJpaRepository;
import io.plutex.audit.log.adapter.out.persistence.projection.AuditLogDtoProjectionAdapter;
import io.plutex.audit.log.entity.query.AuditLog;
import io.plutex.audit.log.usecase.port.out.projection.AuditLogDtoProjection;
import io.plutex.core.ddd.cqrs.usecase.query.Archive;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AuditLogOutboundAdapterConfig {
  @Bean
  public Archive<AuditLog, Long> auditLogArchive(AuditLogJpaRepository auditLogJpaRepository) {
    return new AuditLogArchiveAdapter(auditLogJpaRepository);
  }

  @Bean
  public AuditLogDtoProjection auditLogDtoProjection(AuditLogJpaRepository auditLogJpaRepository) {
    return new AuditLogDtoProjectionAdapter(auditLogJpaRepository);
  }
}
