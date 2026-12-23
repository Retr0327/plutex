package io.plutex.integration.message.testing.internal.broker;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryMessageProducer;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryProducer;
import io.plutex.core.message.broker.adapter.out.publisher.GenericExternalDomainEventPublisher;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ExternalEventPublisherTestConfig {
  @Bean
  ExternalDomainEventPublisher<ExternalDomainEvent> externalDomainEventPublisher(
      InMemoryMessageBroker<Message> log, ExternalDomainEventMapper mapper) {
    var external =
        InMemoryMessageProducer.external(
            new InMemoryProducer<>(log),
            (DomainEventData data) -> new Message(Kind.EXTERNAL, data, null));
    return new GenericExternalDomainEventPublisher<>(external, mapper::toData);
  }
}
