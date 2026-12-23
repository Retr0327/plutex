package io.plutex.integration.message.testing.internal.outbox;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.integration.message.testing.api.outbox.OutboxAssertions;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OutboxTestConfig {
  @Bean
  OutboxAssertions outboxAssertions(DataSource dataSource, DomainEventMapper domainEventMapper) {
    return new JdbcOutboxAssertions(dataSource, domainEventMapper);
  }
}
