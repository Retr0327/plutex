package io.plutex.core.message.broker.adapter.in.consumer.support;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import io.plutex.core.message.broker.adapter.in.consumer.RabbitMQMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.RabbitMQMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.rabbitmq.RabbitMQContainer;

public final class RabbitMQDriver implements BeforeEachCallback, AfterEachCallback {
  private final Duration acknowledgementTimeout;
  private final ConnectionFactory factory = new ConnectionFactory();
  private final String queue = "consumer-test-" + UUID.randomUUID();
  private Connection connection;
  private Channel channel;

  public RabbitMQDriver() {
    this(Duration.ZERO);
  }

  public RabbitMQDriver(Duration acknowledgementTimeout) {
    this.acknowledgementTimeout = acknowledgementTimeout;
  }

  @Override
  public void beforeEach(ExtensionContext context) throws Exception {
    var containers =
        context.getRoot().getStore(ExtensionContext.Namespace.create(RabbitMQDriver.class));
    var broker =
        containers.computeIfAbsent(
            acknowledgementTimeout, RabbitMQDriver::startBroker, RabbitMQContainer.class);
    factory.setHost(broker.getHost());
    factory.setPort(broker.getAmqpPort());
    factory.setUsername(broker.getAdminUsername());
    factory.setPassword(broker.getAdminPassword());
    connection = factory.newConnection();
    channel = connection.createChannel();
    channel.queueDeclare(queue, false, false, false, null);
  }

  private static RabbitMQContainer startBroker(Duration timeout) {
    var broker = new RabbitMQContainer("rabbitmq:3.12");
    if (!timeout.isZero()) {
      broker.withEnv(
          "RABBITMQ_SERVER_ADDITIONAL_ERL_ARGS",
          "-rabbit consumer_timeout " + timeout.toMillis() + " -rabbit channel_tick_interval 1000");
    }
    broker.start();
    return broker;
  }

  public void publish(String... messages) throws IOException {
    for (var message : messages) {
      channel.basicPublish("", queue, null, message.getBytes(StandardCharsets.UTF_8));
    }
  }

  public <M> ConsumerConfiguration<M> configuration(Class<M> type, MessageController<M> handler) {
    return ConsumerConfiguration.of(handler, factory, queue, type);
  }

  public <M> RabbitMQMessageConsumer<M> subscribe(ConsumerConfiguration<M> settings)
      throws IOException {
    var consumer = new RabbitMQMessageConsumer<>(settings);
    try {
      consumer.subscribe();
      return consumer;
    } catch (RuntimeException failure) {
      consumer.close();
      throw failure;
    }
  }

  public int subscribedConsumerCount() throws IOException {
    return channel.queueDeclarePassive(queue).getConsumerCount();
  }

  public int waitingMessageCount() throws IOException {
    return channel.queueDeclarePassive(queue).getMessageCount();
  }

  @Override
  public void afterEach(ExtensionContext context) throws IOException {
    if (Objects.nonNull(connection)) {
      connection.close();
    }
  }
}
