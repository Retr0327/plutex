package io.plutex.core.message.broker.adapter.out.producer;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.messaging.PostEventFailureException;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeoutException;

public final class RabbitMQMessageProducer implements MessageProducer<DomainEventData> {
  private static final AMQP.BasicProperties JSON =
      new AMQP.BasicProperties.Builder().contentType("application/json").deliveryMode(2).build();

  private final ConnectionFactory factory;
  private final String exchange;
  private final long confirmTimeoutMillis;
  private final Deque<PublisherChannel> idleChannels = new ArrayDeque<>();
  private Connection connection;
  private boolean closed;

  public RabbitMQMessageProducer(
      ConnectionFactory factory, String exchange, Duration confirmTimeout) {
    this.exchange = Objects.requireNonNull(exchange);
    this.confirmTimeoutMillis = confirmTimeout.toMillis();
    if (confirmTimeoutMillis < 1) {
      throw new IllegalArgumentException("Confirm timeout must be at least 1 ms");
    }
    this.factory = Objects.requireNonNull(factory).clone();
    this.factory.setAutomaticRecoveryEnabled(false);
  }

  @Override
  public void post(DomainEventData message) {
    send(exchange, message.eventType(), message);
  }

  public void postToQueue(String queueName, DomainEventData message) {
    send("", queueName, message);
  }

  private void send(String destination, String key, DomainEventData message) {
    UUID messageId = message.id();
    try {
      byte[] body = Json.asBytes(message);
      PublisherChannel publisher = acquireChannel();
      boolean reusable = false;
      try {
        boolean confirmed = publisher.publish(destination, key, body, confirmTimeoutMillis);
        reusable = true;
        String returned = publisher.returned;
        if (Objects.nonNull(returned)) {
          throw new PostEventFailureException(
              describe(messageId, destination, key) + " returned " + returned);
        }
        if (!confirmed) {
          throw new PostEventFailureException(describe(messageId, destination, key) + " rejected");
        }
      } finally {
        if (reusable) {
          releaseChannel(publisher);
        } else {
          discard(publisher.channel);
        }
      }
    } catch (PostEventFailureException failure) {
      throw failure;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new PostEventFailureException(
          describe(messageId, destination, key) + " interrupted", e);
    } catch (IOException | TimeoutException | RuntimeException e) {
      throw new PostEventFailureException(
          describe(messageId, destination, key) + " publication unconfirmed", e);
    }
  }

  private static String describe(UUID messageId, String destination, String key) {
    return messageId + " -> " + destination + "/" + key;
  }

  private synchronized PublisherChannel acquireChannel() throws IOException, TimeoutException {
    if (closed) {
      throw new IllegalStateException("Producer is closed");
    }
    if (Objects.isNull(connection) || !connection.isOpen()) {
      idleChannels.clear();
      connection = factory.newConnection("publisher-" + exchange);
    }
    while (!idleChannels.isEmpty()) {
      PublisherChannel candidate = idleChannels.removeFirst();
      if (candidate.channel.isOpen()) {
        return candidate;
      }
    }
    Channel channel = Objects.requireNonNull(connection.createChannel(), "No channel available");
    try {
      return new PublisherChannel(channel);
    } catch (IOException | RuntimeException e) {
      discard(channel);
      throw e;
    }
  }

  private synchronized void releaseChannel(PublisherChannel publisher) {
    Channel channel = publisher.channel;
    if (!closed && channel.getConnection() == connection && channel.isOpen()) {
      idleChannels.addLast(publisher);
    }
  }

  private static void discard(Channel channel) {
    try {
      channel.abort();
    } catch (IOException | RuntimeException failure) {
      System.getLogger(RabbitMQMessageProducer.class.getName())
          .log(System.Logger.Level.WARNING, "Cannot abort publisher channel", failure);
    }
  }

  @Override
  public synchronized void close() throws IOException {
    if (closed) {
      return;
    }
    closed = true;
    idleChannels.clear();
    if (Objects.nonNull(connection) && connection.isOpen()) {
      connection.close();
    }
  }

  private static final class PublisherChannel {
    private final Channel channel;
    // Each borrower publishes one message. The client reports returns on its I/O thread.
    private volatile String returned;

    private PublisherChannel(Channel channel) throws IOException {
      this.channel = channel;
      channel.confirmSelect();
      channel.addReturnListener(reply -> returned = reply.getReplyText());
    }

    private boolean publish(String destination, String key, byte[] body, long timeoutMillis)
        throws IOException, InterruptedException, TimeoutException {
      returned = null;
      channel.basicPublish(destination, key, true, JSON, body);
      return channel.waitForConfirms(timeoutMillis);
    }
  }
}
