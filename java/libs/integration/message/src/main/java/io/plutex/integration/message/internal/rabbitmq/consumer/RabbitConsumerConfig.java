package io.plutex.integration.message.internal.rabbitmq.consumer;

import com.rabbitmq.client.ConnectionFactory;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.broker.adapter.in.consumer.RabbitMQMessageConsumer;
import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.integration.message.internal.inbox.api.InboxMessageControllerFactory;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitConsumerConfig implements SmartLifecycle {
  private static final System.Logger LOG = System.getLogger(RabbitConsumerConfig.class.getName());

  private final ObjectProvider<ConsumerRegistration> registrations;
  private final InboxMessageControllerFactory inboxControllerFactory;
  private final ConnectionFactory factory;
  private final Map<String, RabbitMQMessageConsumer<DomainEventData>> consumers =
      new LinkedHashMap<>();
  private boolean running;

  RabbitConsumerConfig(
      ObjectProvider<ConsumerRegistration> registrations,
      InboxMessageControllerFactory inboxControllerFactory,
      CachingConnectionFactory connectionFactory) {
    this.registrations = registrations;
    this.inboxControllerFactory = inboxControllerFactory;
    this.factory = connectionFactory.getRabbitConnectionFactory().clone();
    factory.setAutomaticRecoveryEnabled(true);
    factory.setTopologyRecoveryEnabled(true);
  }

  @Override
  public synchronized void start() {
    if (isRunning()) {
      return;
    }
    var routes = ConsumerRegistration.index(registrations.stream());
    try {
      routes.forEach(this::subscribe);
      running = true;
    } catch (RuntimeException e) {
      stop();
      throw e;
    }
  }

  private void subscribe(String queue, ConsumerRegistration registration) {
    var controller =
        inboxControllerFactory.create(
            registration,
            failure ->
                LOG.log(System.Logger.Level.ERROR, "Inbox delivery failed for " + queue, failure));
    var rabbitConfig =
        RabbitMQMessageConsumer.ConsumerConfiguration.ofDelivery(
            controller, factory, queue, DomainEventData.class);
    var consumer = new RabbitMQMessageConsumer<>(rabbitConfig);
    consumers.put(queue, consumer);
    consumer.subscribe();
  }

  @Override
  public synchronized void stop() {
    consumers.forEach(
        (queue, consumer) -> {
          try {
            consumer.close();
          } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "Cannot close consumer for " + queue, e);
          }
        });
    consumers.clear();
    running = false;
  }

  @Override
  public synchronized boolean isRunning() {
    return running;
  }
}
