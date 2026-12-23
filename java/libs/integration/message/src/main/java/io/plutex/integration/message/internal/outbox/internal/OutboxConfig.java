package io.plutex.integration.message.internal.outbox.internal;

import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.ddd.usecase.port.out.repository.impl.outbox.OutboxRepositoryPeer;
import io.plutex.integration.common.api.env.Env;
import io.plutex.integration.message.api.outbox.RelayOutbox;
import io.plutex.integration.message.internal.outbox.internal.persistence.jpa.repository.OutboxJpaRepository;
import io.plutex.integration.message.internal.outbox.internal.service.OutboxRepositoryPeerFactory;
import io.plutex.integration.message.internal.outbox.internal.service.RelayOutboxService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
@EntityScan
@EnableJpaRepositories
public class OutboxConfig {
  @Bean
  public OutboxRepositoryPeer.Factory outboxRepositoryPeerFactory(
      OutboxJpaRepository outboxJpaRepository, PlatformTransactionManager transactionManager) {
    return new OutboxRepositoryPeerFactory(
        new TransactionTemplate(transactionManager), outboxJpaRepository);
  }

  @Bean(destroyMethod = "shutdown")
  public ExecutorService outboxRelayExecutor(Env env) {
    int limit = env.getMessaging().getOutbox().getMaxConcurrentGroups();
    return Executors.newFixedThreadPool(limit);
  }

  @Bean
  public RelayOutbox relayOutbox(
      OutboxJpaRepository repository,
      DomainEventDataPublisher publisher,
      @Qualifier("outboxRelayExecutor") ExecutorService executor) {
    return new RelayOutboxService(repository, publisher, executor);
  }
}
