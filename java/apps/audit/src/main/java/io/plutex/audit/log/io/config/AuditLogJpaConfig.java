package io.plutex.audit.log.io.config;

import io.plutex.audit.log.adapter.out.persistence.jpa.AuditLogJpaRepository;
import io.plutex.audit.log.usecase.port.out.AuditLogData;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration(proxyBeanMethods = false)
@EntityScan(basePackageClasses = AuditLogData.class)
@EnableJpaRepositories(basePackageClasses = AuditLogJpaRepository.class)
public class AuditLogJpaConfig {}
