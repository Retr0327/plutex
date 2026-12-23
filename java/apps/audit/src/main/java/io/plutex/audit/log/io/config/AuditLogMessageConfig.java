package io.plutex.audit.log.io.config;

import io.plutex.audit.common.adapter.in.messaging.AuditMessagingQueues;
import io.plutex.audit.log.adapter.in.message.external.ProcessRecordChangedMessageController;
import io.plutex.audit.log.usecase.port.in.WhenRecordChangedAppendAuditLogMaterializer;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.core.message.subscription.EventSubscriptions;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents;
import java.util.Objects;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AuditLogMessageConfig {
  private final ExternalDomainEventMapper externalDomainEventMapper;

  public AuditLogMessageConfig(ExternalDomainEventMapper externalDomainEventMapper) {
    this.externalDomainEventMapper = Objects.requireNonNull(externalDomainEventMapper);
  }

  @Bean
  public ConsumerRegistration recordChangedForAuditLogConsumer(
      WhenRecordChangedAppendAuditLogMaterializer materializer) {

    var subscription =
        EventSubscriptions.external(
            AuditMessagingQueues.ExternalDomainEvent.LOG_APPEND,
            externalDomainEventMapper,
            Set.of(ExternalAuditLogEvents.RecordChanged.class));

    var controller = new ProcessRecordChangedMessageController(materializer);

    return new ConsumerRegistration(subscription, controller);
  }
}
