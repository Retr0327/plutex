package io.plutex.billing.testing;

import io.plutex.billing.common.io.config.BillingDomainEventMapperConfig;
import io.plutex.integration.common.internal.env.EnvConfig;
import io.plutex.integration.common.internal.externalevent.ExternalDomainEventConfig;
import io.plutex.integration.message.internal.inbox.internal.InboxConfig;
import io.plutex.integration.message.internal.outbox.internal.OutboxConfig;
import io.plutex.integration.message.testing.internal.broker.BrokerTestConfig;
import io.plutex.integration.message.testing.internal.broker.ExternalEventPublisherTestConfig;
import io.plutex.integration.message.testing.internal.inbox.InboxTestConfig;
import io.plutex.integration.message.testing.internal.outbox.OutboxTestConfig;
import io.plutex.integration.rdb.internal.RdbConfig;
import io.plutex.integration.rdb.testing.internal.reset.ResetTestConfig;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@EnableAutoConfiguration
@Import({
  BillingDomainEventMapperConfig.class,
  EnvConfig.class,
  ExternalDomainEventConfig.class,
  RdbConfig.class,
  InboxConfig.class,
  OutboxConfig.class,
  BrokerTestConfig.class,
  ExternalEventPublisherTestConfig.class,
  InboxTestConfig.class,
  OutboxTestConfig.class,
  ResetTestConfig.class
})
class BillingTestConfig {}
