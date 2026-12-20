package io.plutex.integration.rdb.testing.internal.reset;

import io.plutex.integration.rdb.testing.api.reset.DatabaseReset;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration(proxyBeanMethods = false)
public class ResetTestConfig {
  @Bean
  @Lazy
  DatabaseReset databaseReset(DataSource dataSource) {
    return new JdbcDatabaseReset(dataSource);
  }
}
