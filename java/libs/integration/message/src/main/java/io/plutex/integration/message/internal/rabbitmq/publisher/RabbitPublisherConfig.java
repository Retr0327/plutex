package io.plutex.integration.message.internal.rabbitmq.publisher;

import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.core.message.broker.adapter.out.producer.RabbitMQMessageProducer;
import io.plutex.core.message.broker.adapter.out.publisher.GenericDomainEventDataPublisher;
import io.plutex.core.message.broker.adapter.out.publisher.GenericExternalDomainEventPublisher;
import io.plutex.integration.message.internal.rabbitmq.RabbitExchanges;
import java.time.Duration;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitPublisherConfig {
  private static final Duration CONFIRM_TIMEOUT = Duration.ofSeconds(3);

  @Bean(destroyMethod = "close")
  RabbitMQMessageProducer internalMessageProducer(CachingConnectionFactory factory) {
    return new RabbitMQMessageProducer(
        factory.getRabbitConnectionFactory(),
        RabbitExchanges.INTERNAL_DOMAIN_EVENTS,
        CONFIRM_TIMEOUT);
  }

  @Bean(destroyMethod = "close")
  RabbitMQMessageProducer externalMessageProducer(CachingConnectionFactory factory) {
    return new RabbitMQMessageProducer(
        factory.getRabbitConnectionFactory(),
        RabbitExchanges.EXTERNAL_DOMAIN_EVENTS,
        CONFIRM_TIMEOUT);
  }

  @Bean
  DomainEventDataPublisher domainEventDataPublisher(
      @Qualifier("internalMessageProducer") RabbitMQMessageProducer producer) {
    return new GenericDomainEventDataPublisher(producer, producer::postToQueue);
  }

  @Bean
  ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher(
      @Qualifier("externalMessageProducer") RabbitMQMessageProducer producer,
      ExternalDomainEventMapper mapper) {
    return new GenericExternalDomainEventPublisher<>(producer, mapper::toData);
  }
}
