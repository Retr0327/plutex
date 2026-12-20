package io.plutex.integration.rdb.internal;

import io.plutex.integration.rdb.api.CreatedSerialIdHolder;
import io.plutex.integration.rdb.api.TransactionRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionOperations;

@Configuration(proxyBeanMethods = false)
public class RdbConfig {
  @Bean
  public TransactionRunner transactionRunner(TransactionOperations transactionOperations) {
    return new SpringTransactionRunner(transactionOperations);
  }

  @Bean
  public CreatedSerialIdHolder createdSerialIdHolder() {
    return new SpringCreatedSerialIdHolder();
  }
}
