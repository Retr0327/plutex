package io.plutex.integration.message.testing.internal.inbox;

import io.plutex.integration.message.testing.api.inbox.InboxAssertions;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class InboxTestConfig {
  @Bean
  InboxAssertions inboxAssertions(DataSource dataSource) {
    return new JdbcInboxAssertions(dataSource);
  }
}
