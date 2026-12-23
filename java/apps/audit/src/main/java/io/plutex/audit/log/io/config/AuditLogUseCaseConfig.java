package io.plutex.audit.log.io.config;

import io.plutex.audit.log.entity.query.AuditLog;
import io.plutex.audit.log.entity.query.AuditLogProjector;
import io.plutex.audit.log.usecase.port.in.GetAuditLogListUseCase;
import io.plutex.audit.log.usecase.port.in.WhenRecordChangedAppendAuditLogMaterializer;
import io.plutex.audit.log.usecase.port.out.projection.AuditLogDtoProjection;
import io.plutex.audit.log.usecase.service.AppendAuditLogWhenRecordChangedService;
import io.plutex.audit.log.usecase.service.GetAuditLogListService;
import io.plutex.core.ddd.cqrs.usecase.query.Archive;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AuditLogUseCaseConfig {
  @Bean
  public GetAuditLogListUseCase getAuditLogListUseCase(
      AuditLogDtoProjection auditLogDtoProjection) {
    return new GetAuditLogListService(auditLogDtoProjection);
  }

  @Bean
  public AuditLogProjector auditLogProjector() {
    return new AuditLogProjector();
  }

  @Bean
  public WhenRecordChangedAppendAuditLogMaterializer materializeAuditLogUseCase(
      Archive<AuditLog, Long> auditLogArchive,
      AuditLogProjector auditLogProjector,
      ExternalDomainEventMapper externalDomainEventMapper) {
    return new AppendAuditLogWhenRecordChangedService(
        auditLogArchive, auditLogProjector, externalDomainEventMapper);
  }
}
