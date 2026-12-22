package io.plutex.audit.testing;

import io.plutex.integration.common.internal.env.EnvConfig;
import io.plutex.integration.common.internal.externalevent.ExternalDomainEventConfig;
import io.plutex.integration.message.internal.inbox.internal.InboxConfig;
import io.plutex.integration.message.testing.internal.broker.BrokerTestConfig;
import io.plutex.integration.message.testing.internal.broker.ExternalEventPublisherTestConfig;
import io.plutex.integration.message.testing.internal.inbox.InboxTestConfig;
import io.plutex.integration.rdb.testing.internal.reset.ResetTestConfig;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration
@Import({
  EnvConfig.class,
  ExternalDomainEventConfig.class,
  InboxConfig.class,
  BrokerTestConfig.class,
  ExternalEventPublisherTestConfig.class,
  InboxTestConfig.class,
  ResetTestConfig.class
})
class AuditTestConfig {}
