package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.controller.adapter.in.MessageController;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * {@code InMemoryMessageConsumer} polls an {@link InMemoryConsumer} and passes each matching
 * message to the message controller, in order. The consumer skips records that do not match,
 * advancing the index without decoding them.
 *
 * <p>When the controller throws before acknowledgement or returns with an unacknowledged {@link
 * Delivery}, the same message is retried in place with an exponential backoff (starting at {@code
 * pollTimeout}, doubling up to {@code maxBackoff}). No later message is handled in the meantime.
 * After {@code maxRetries} retries, the failure is logged and the message is passed to the
 * dead-letter handler. With {@link Delivery.OnExhaustion#ACKNOWLEDGE ACKNOWLEDGE}, the consumer
 * moves on to the next message. With {@link Delivery.OnExhaustion#REQUEUE REQUEUE}, the index stays
 * on the same record for the next poll.
 *
 * <p>When polling, filtering, or decoding fails, the exception propagates and the index stays where
 * it was. Such failures are neither retried nor passed to the dead-letter handler.
 *
 * @param <BrokerRecord> the type of record polled from the broker
 * @param <Message> the type of message decoded from a matching record
 */
public final class InMemoryMessageConsumer<BrokerRecord, Message>
    extends ActiveMessageConsumer<Delivery<Message>> {
  private static final System.Logger LOG =
      System.getLogger(InMemoryMessageConsumer.class.getName());
  private static final int DEFAULT_MAX_POLL_RECORDS = 20;
  private static final Duration DEFAULT_POLL_TIMEOUT = Duration.ofMillis(100);

  private final ConsumerConfiguration<BrokerRecord, Message> configuration;
  private final HandlerRetrier<Message> retrier;
  private volatile boolean closed;
  private volatile int position;

  public InMemoryMessageConsumer(ConsumerConfiguration<BrokerRecord, Message> configuration) {
    super(configuration.messageController());
    this.configuration = configuration;
    this.retrier =
        new HandlerRetrier<>(
            configuration.maxRetries(),
            configuration.pollTimeout(),
            configuration.maxBackoff(),
            configuration.deadLetterHandler(),
            () -> closed,
            LOG);
  }

  /**
   * The poll timeout is also the initial backoff. A filtered record still advances the position.
   */
  public record ConsumerConfiguration<BrokerRecord, Message>(
      InMemoryConsumer<BrokerRecord> consumer,
      Predicate<BrokerRecord> matches,
      Function<BrokerRecord, Message> decode,
      MessageController<Delivery<Message>> messageController,
      int maxPollRecords,
      Duration pollTimeout,
      int maxRetries,
      Duration maxBackoff,
      BiConsumer<Message, Exception> deadLetterHandler,
      Delivery.OnExhaustion onExhaustion) {

    public ConsumerConfiguration {
      Objects.requireNonNull(consumer);
      Objects.requireNonNull(matches);
      Objects.requireNonNull(decode);
      Objects.requireNonNull(messageController);
      Objects.requireNonNull(deadLetterHandler);
      Objects.requireNonNull(onExhaustion);
      if (maxPollRecords < 1) {
        throw new IllegalArgumentException("maxPollRecords must be positive");
      }
      if (Objects.requireNonNull(pollTimeout).compareTo(Duration.ZERO) <= 0) {
        throw new IllegalArgumentException("pollTimeout must be positive");
      }
      if (maxRetries < 0) {
        throw new IllegalArgumentException("maxRetries must be non-negative");
      }
      if (Objects.requireNonNull(maxBackoff).compareTo(pollTimeout) < 0) {
        throw new IllegalArgumentException("maxBackoff must be at least pollTimeout");
      }
    }

    public static <M> ConsumerConfiguration<M, M> of(
        InMemoryConsumer<M> consumer, MessageController<M> controller, Class<M> messageClass) {
      return new ConsumerConfiguration<>(
          consumer,
          record -> true,
          messageClass::cast,
          Delivery.direct(controller),
          DEFAULT_MAX_POLL_RECORDS,
          DEFAULT_POLL_TIMEOUT,
          HandlerRetrier.DEFAULT_MAX_RETRIES,
          HandlerRetrier.DEFAULT_MAX_BACKOFF,
          HandlerRetrier.noOpDeadLetterHandler(),
          Delivery.OnExhaustion.ACKNOWLEDGE);
    }

    public static <M> ConsumerConfiguration<M, M> ofDelivery(
        InMemoryConsumer<M> consumer,
        MessageController<Delivery<M>> controller,
        Class<M> messageClass) {
      return ofDelivery(consumer, record -> true, messageClass::cast, controller);
    }

    public static <R, M> ConsumerConfiguration<R, M> ofDelivery(
        InMemoryConsumer<R> consumer,
        Predicate<R> matches,
        Function<R, M> decode,
        MessageController<Delivery<M>> controller) {
      return new ConsumerConfiguration<>(
          consumer,
          matches,
          decode,
          controller,
          DEFAULT_MAX_POLL_RECORDS,
          DEFAULT_POLL_TIMEOUT,
          HandlerRetrier.DEFAULT_MAX_RETRIES,
          HandlerRetrier.DEFAULT_MAX_BACKOFF,
          HandlerRetrier.noOpDeadLetterHandler(),
          Delivery.OnExhaustion.REQUEUE);
    }

    public ConsumerConfiguration<BrokerRecord, Message> withMaxPollRecords(int maxPollRecords) {
      return new ConsumerConfiguration<>(
          consumer,
          matches,
          decode,
          messageController,
          maxPollRecords,
          pollTimeout,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }

    public ConsumerConfiguration<BrokerRecord, Message> withPollTimeout(Duration pollTimeout) {
      return new ConsumerConfiguration<>(
          consumer,
          matches,
          decode,
          messageController,
          maxPollRecords,
          pollTimeout,
          maxRetries,
          pollTimeout.compareTo(maxBackoff) > 0 ? pollTimeout : maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }

    public ConsumerConfiguration<BrokerRecord, Message> withMaxRetries(int maxRetries) {
      return new ConsumerConfiguration<>(
          consumer,
          matches,
          decode,
          messageController,
          maxPollRecords,
          pollTimeout,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }

    public ConsumerConfiguration<BrokerRecord, Message> withMaxBackoff(Duration maxBackoff) {
      return new ConsumerConfiguration<>(
          consumer,
          matches,
          decode,
          messageController,
          maxPollRecords,
          pollTimeout,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }

    public ConsumerConfiguration<BrokerRecord, Message> withDeadLetterHandler(
        BiConsumer<Message, Exception> deadLetterHandler) {
      return new ConsumerConfiguration<>(
          consumer,
          matches,
          decode,
          messageController,
          maxPollRecords,
          pollTimeout,
          maxRetries,
          maxBackoff,
          deadLetterHandler,
          onExhaustion);
    }
  }

  public synchronized boolean pollUntil(int end) {
    while (position < end && !closed) {
      var records =
          configuration
              .consumer()
              .poll(position, Math.min(end - position, configuration.maxPollRecords()));
      if (records.isEmpty()) {
        return false;
      }
      for (BrokerRecord record : records) {
        if (closed || Thread.currentThread().isInterrupted()) {
          return false;
        }
        if (!configuration.matches().test(record)) {
          position++;
          continue;
        }
        int current = position;
        if (!retrier.deliver(
            messageController,
            configuration.decode().apply(record),
            "index=" + current,
            () -> position = current + 1,
            configuration.onExhaustion())) {
          return false;
        }
      }
    }
    return position == end;
  }

  @Override
  public void run() {
    while (!closed && !Thread.currentThread().isInterrupted()) {
      int end = configuration.consumer().size();
      if (end > position && pollUntil(end)) {
        continue;
      }
      try {
        Thread.sleep(configuration.pollTimeout());
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
  }

  public int getCurrentIndex() {
    return position;
  }

  public synchronized void reset() {
    position = 0;
  }

  @Override
  public void close() {
    closed = true;
  }
}
