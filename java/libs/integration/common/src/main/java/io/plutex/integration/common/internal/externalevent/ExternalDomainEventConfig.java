package io.plutex.integration.common.internal.externalevent;

import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventTypeMapper;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ExternalDomainEventConfig {
  @Bean
  public ExternalDomainEventMapper externalDomainEventMapper() {
    ExternalDomainEventTypeMapper typeMapper = ExternalDomainEventTypeMapper.create();
    List<ExternalDomainEventTypeMapper> externalDomainEventTypeMappers =
        List.of(ExternalAuditLogEvents.mapper());

    for (ExternalDomainEventTypeMapper externalDomainEventTypeMapper :
        externalDomainEventTypeMappers) {
      externalDomainEventTypeMapper.getMap().forEach(typeMapper::put);
    }
    return new ExternalDomainEventMapper(typeMapper);
  }
}
