package io.plutex.integration.message.internal.inbox.internal;

import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.integration.common.api.env.Env;
import io.plutex.integration.message.api.inbox.RelayInbox;
import io.plutex.integration.message.internal.inbox.api.InboxMessageControllerFactory;
import io.plutex.integration.message.internal.inbox.internal.persistence.jpa.InboxJpaRepository;
import io.plutex.integration.message.internal.inbox.internal.service.RelayInboxService;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
@EntityScan
@EnableJpaRepositories
public class InboxConfig {
  @Bean
  public InboxMessageControllerFactory inboxMessageControllerFactory(
      Env env,
      InboxJpaRepository inboxJpaRepository,
      PlatformTransactionManager transactionManager) {
    var inboxEnv = env.getMessaging().getInbox();
    TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
    transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    return (registration, onFailure) ->
        new InboxMessageController(
            registration, inboxEnv, inboxJpaRepository, transactionTemplate, onFailure);
  }

  @Bean
  public RelayInbox relayInbox(
      InboxJpaRepository repository, DomainEventDataPublisher publisher, Env env) {
    return new RelayInboxService(repository, publisher, env.getMessaging().getInbox());
  }
}
