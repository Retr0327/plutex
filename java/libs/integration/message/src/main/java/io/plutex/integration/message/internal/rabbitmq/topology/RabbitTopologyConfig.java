package io.plutex.integration.message.internal.rabbitmq.topology;

import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.core.message.subscription.EventSubscription;
import io.plutex.integration.message.internal.rabbitmq.RabbitExchanges;
import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitTopologyConfig {
  @Bean
  SmartInitializingSingleton rabbitTopologyInitializer(ObjectProvider<AmqpAdmin> admin) {
    // Even publish-only workers need exchanges declared before their first publish
    // because native clients bypass Spring's ConnectionListener.
    return () -> admin.ifAvailable(AmqpAdmin::initialize);
  }

  @Bean
  public Declarables domainEventTopology(ObjectProvider<ConsumerRegistration> registrations) {
    TopicExchange internalExchange =
        new TopicExchange(RabbitExchanges.INTERNAL_DOMAIN_EVENTS, true, false);
    TopicExchange externalExchange =
        new TopicExchange(RabbitExchanges.EXTERNAL_DOMAIN_EVENTS, true, false);

    List<Declarable> declarables = new ArrayList<>();
    declarables.add(internalExchange);
    declarables.add(externalExchange);

    for (var registration : ConsumerRegistration.index(registrations.stream()).values()) {
      EventSubscription subscription = registration.subscription();
      TopicExchange exchange =
          subscription.kind() == EventSubscription.Kind.EXTERNAL
              ? externalExchange
              : internalExchange;

      Queue queue = QueueBuilder.durable(subscription.consumer()).build();
      declarables.add(queue);
      for (String eventType : subscription.eventTypes()) {
        declarables.add(BindingBuilder.bind(queue).to(exchange).with(eventType));
      }
    }
    return new Declarables(declarables);
  }
}
