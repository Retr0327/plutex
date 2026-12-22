package io.plutex.core.message.broker.adapter.in.consumer;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import io.plutex.core.common.json.Json;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeoutException;
import java.util.function.BiConsumer;

/**
 * {@code RabbitMQMessageConsumer} consumes a RabbitMQ queue and passes each deserialized message to
 * the message controller, in order.
 *
 * <p>When the controller throws before acknowledgement or returns with an unacknowledged {@link
 * Delivery}, the same delivery is retried in place with an exponential backoff (starting at 100 ms,
 * doubling up to {@code maxBackoff}). No later delivery is handled in the meantime. After {@code
 * maxRetries} retries, the failure is logged and the message is passed to the dead-letter handler.
 * Depending on {@link Delivery.OnExhaustion}, the consumer acknowledges the delivery or requeues
 * it.
 *
 * <p>When a message cannot be deserialized, the consumer logs the error, rejects the delivery
 * without requeueing it, and continues receiving. A failed acknowledgement is logged. Neither
 * failure triggers a local retry or a call to the dead-letter handler. Call {@link #close()} to
 * release the connection.
 *
 * <p>Retries block the delivery, and a callback consumer cannot extend the time the broker allows
 * for acknowledging it. The total time spent on one delivery, retries included, must stay below the
 * broker's {@code consumer_timeout} (30 minutes by default). If the broker closes the channel
 * during backoff, it requeues unacknowledged deliveries and the consumer stops retrying without
 * passing the message to the dead-letter handler.
 *
 * @param <Message> the type of message deserialized from the delivery body
 */
public final class RabbitMQMessageConsumer<Message>
    extends CallbackMessageConsumer<Delivery<Message>> {
  private static final System.Logger LOG =
      System.getLogger(RabbitMQMessageConsumer.class.getName());
  private static final Duration INITIAL_BACKOFF = Duration.ofMillis(100);
  private static final int PREFETCH = 250; // Preserve the previous listener's in-flight limit.

  private final Connection connection;
  private final Channel channel;
  private final String queue;
  private final Class<Message> messageClass;
  private final HandlerRetrier<Message> retrier;
  private final Delivery.OnExhaustion onExhaustion;
  private boolean subscribed;
  private volatile boolean closed;

  public RabbitMQMessageConsumer(ConsumerConfiguration<Message> configuration) {
    super(configuration.messageController());
    this.queue = configuration.queueName();
    this.messageClass = configuration.messageClass();
    this.onExhaustion = configuration.onExhaustion();
    try {
      connection = configuration.connectionFactory().newConnection(queue);
    } catch (IOException | TimeoutException e) {
      throw new IllegalStateException("Cannot connect consumer for " + queue, e);
    }
    try {
      channel = Objects.requireNonNull(connection.createChannel(), "No channel available");
      channel.queueDeclarePassive(queue);
      channel.basicQos(PREFETCH);
    } catch (IOException | RuntimeException e) {
      connection.abort();
      throw new IllegalStateException("Cannot prepare consumer for " + queue, e);
    }
    this.retrier =
        new HandlerRetrier<>(
            configuration.maxRetries(),
            INITIAL_BACKOFF,
            configuration.maxBackoff(),
            configuration.deadLetterHandler(),
            () -> closed || !channel.isOpen(),
            LOG);
  }

  /**
   * Settings for one RabbitMQ queue. Each delivery gets up to five retries by default, starting at
   * 100 ms and doubling up to maxBackoff. Set maxRetries to zero to skip local retries.
   *
   * <p>The dead-letter handler receives the message and last failure once per exhausted delivery.
   * Direct consumers acknowledge it. Explicit delivery controllers leave it for redelivery.
   */
  public record ConsumerConfiguration<Message>(
      MessageController<Delivery<Message>> messageController,
      ConnectionFactory connectionFactory,
      String queueName,
      Class<Message> messageClass,
      int maxRetries,
      Duration maxBackoff,
      BiConsumer<Message, Exception> deadLetterHandler,
      Delivery.OnExhaustion onExhaustion) {
    public ConsumerConfiguration {
      Objects.requireNonNull(messageController);
      Objects.requireNonNull(connectionFactory);
      Objects.requireNonNull(queueName);
      Objects.requireNonNull(messageClass);
      Objects.requireNonNull(deadLetterHandler);
      Objects.requireNonNull(onExhaustion);
      if (maxRetries < 0) {
        throw new IllegalArgumentException("maxRetries must be non-negative");
      }
      if (Objects.requireNonNull(maxBackoff).compareTo(INITIAL_BACKOFF) < 0) {
        throw new IllegalArgumentException("maxBackoff must be at least 100 ms");
      }
    }

    public static <Message> ConsumerConfiguration<Message> of(
        MessageController<Message> messageController,
        String host,
        int port,
        String queueName,
        Class<Message> messageClass) {
      var factory = new ConnectionFactory();
      factory.setHost(host);
      factory.setPort(port);
      return of(messageController, factory, queueName, messageClass);
    }

    public static <Message> ConsumerConfiguration<Message> of(
        MessageController<Message> messageController,
        ConnectionFactory factory,
        String queueName,
        Class<Message> messageClass) {
      return new ConsumerConfiguration<>(
          Delivery.direct(messageController),
          factory,
          queueName,
          messageClass,
          HandlerRetrier.DEFAULT_MAX_RETRIES,
          HandlerRetrier.DEFAULT_MAX_BACKOFF,
          HandlerRetrier.noOpDeadLetterHandler(),
          Delivery.OnExhaustion.ACKNOWLEDGE);
    }

    public static <Message> ConsumerConfiguration<Message> ofDelivery(
        MessageController<Delivery<Message>> messageController,
        ConnectionFactory factory,
        String queueName,
        Class<Message> messageClass) {
      return new ConsumerConfiguration<>(
          messageController,
          factory,
          queueName,
          messageClass,
          HandlerRetrier.DEFAULT_MAX_RETRIES,
          HandlerRetrier.DEFAULT_MAX_BACKOFF,
          HandlerRetrier.noOpDeadLetterHandler(),
          Delivery.OnExhaustion.REQUEUE);
    }

    public ConsumerConfiguration<Message> withMaxRetries(int maxRetries) {
      return new ConsumerConfiguration<>(
          messageController,
          connectionFactory,
          queueName,
          messageClass,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }

    public ConsumerConfiguration<Message> withMaxBackoff(Duration maxBackoff) {
      return new ConsumerConfiguration<>(
          messageController,
          connectionFactory,
          queueName,
          messageClass,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }

    public ConsumerConfiguration<Message> withDeadLetterHandler(
        BiConsumer<Message, Exception> deadLetterHandler) {
      return new ConsumerConfiguration<>(
          messageController,
          connectionFactory,
          queueName,
          messageClass,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }
  }

  @Override
  public synchronized void subscribe() {
    if (closed || subscribed) {
      throw new IllegalStateException("Consumer already started or closed for " + queue);
    }
    try {
      channel.basicConsume(
          queue,
          false,
          (_, delivery) -> onDelivery(delivery),
          tag ->
              LOG.log(
                  System.Logger.Level.ERROR, "Subscription cancelled for " + queue + " / " + tag));
      subscribed = true;
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot subscribe to " + queue, e);
    }
  }

  private void onDelivery(com.rabbitmq.client.Delivery raw) throws IOException {
    if (closed || !channel.isOpen()) {
      return;
    }
    long tag = raw.getEnvelope().getDeliveryTag();
    Message message;
    try {
      message = deserialize(raw.getBody());
    } catch (RuntimeException malformed) {
      LOG.log(
          System.Logger.Level.WARNING, "Rejecting malformed delivery for " + queue + " / " + tag);
      channel.basicReject(tag, false);
      return;
    }

    String identity = queue + "#" + tag;
    try {
      boolean settled =
          retrier.deliver(
              messageController, message, identity, () -> acknowledge(tag), onExhaustion);
      if (!settled && !closed && channel.isOpen()) {
        LOG.log(System.Logger.Level.WARNING, "Requeueing " + identity);
        channel.basicNack(tag, false, true);
      }
    } catch (RuntimeException e) {
      LOG.log(System.Logger.Level.ERROR, "Delivery failed for " + identity, e);
    }
  }

  private Message deserialize(byte[] body) {
    if (messageClass == String.class) {
      return messageClass.cast(new String(body, StandardCharsets.UTF_8));
    }
    return Objects.requireNonNull(Json.readAs(body, messageClass));
  }

  private void acknowledge(long tag) {
    try {
      channel.basicAck(tag, false);
    } catch (IOException | RuntimeException e) {
      LOG.log(System.Logger.Level.WARNING, "ACK failed for " + queue + " / " + tag, e);
    }
  }

  @Override
  public synchronized void close() throws IOException {
    if (closed) {
      return;
    }
    closed = true;
    try (connection) {
      if (channel.isOpen()) {
        channel.close();
      }
    } catch (TimeoutException e) {
      throw new IOException("Cannot close channel for " + queue, e);
    }
  }
}
