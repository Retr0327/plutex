package io.plutex.audit.testing;

import io.plutex.audit.log.io.config.AuditLogJpaConfig;
import io.plutex.audit.log.io.config.AuditLogMessageConfig;
import io.plutex.audit.log.io.config.AuditLogOutboundAdapterConfig;
import io.plutex.audit.log.io.config.AuditLogUseCaseConfig;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.context.annotation.Import;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Import({
  AuditLogJpaConfig.class,
  AuditLogMessageConfig.class,
  AuditLogOutboundAdapterConfig.class,
  AuditLogUseCaseConfig.class
})
public @interface WithAuditLog {}
