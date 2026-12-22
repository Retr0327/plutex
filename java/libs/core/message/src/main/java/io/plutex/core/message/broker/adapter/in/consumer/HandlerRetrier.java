package io.plutex.core.message.broker.adapter.in.consumer;

import io.plutex.core.message.controller.adapter.in.MessageController;
import io.plutex.core.message.controller.adapter.in.MessageControllerException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * {@code HandlerRetrier} runs a message handler and, when it throws, retries it in place on the
 * calling thread with an exponential backoff. Once the retries are used up, the failure is logged
 * and the message is handed to the dead-letter handler. For a {@link Delivery}, the configured
 * {@link Delivery.OnExhaustion} determines whether to acknowledge the message or leave it for
 * redelivery.
 *
 * <p>Retrying in place preserves message order by keeping the caller on the same message between
 * attempts. Returning with an unacknowledged delivery also counts as a failure. An exception after
 * acknowledgement is logged without retrying the message.
 *
 * <p>The message content can be large or sensitive, so this class logs only the message identity
 * and the message class name.
 *
 * @param <M> the type of message being retried
 */
final class HandlerRetrier<M> {
  enum Outcome {
    /** The handler completed normally. */
    SUCCEEDED,
    /** The retry budget was exhausted and the dead-letter callback was invoked. */
    DEAD_LETTERED,
    /**
     * The wait ended early because the consumer closed, its thread was interrupted, or the consumer
     * no longer holds the message.
     */
    ABORTED
  }

  /** How the time between two attempts is spent. */
  @FunctionalInterface
  interface BackoffWaiter {
    /**
     * Waits for the given time.
     *
     * @return {@code false} when the wait was cut short and the message must not be retried
     */
    boolean await(Duration backoff);
  }

  static final int DEFAULT_MAX_RETRIES = 5;
  static final Duration DEFAULT_MAX_BACKOFF = Duration.ofSeconds(10);

  /** Longest uninterrupted sleep, so that closing a consumer takes effect promptly. */
  private static final long SLEEP_SLICE_MILLIS = 50;

  private final int maxRetries;
  private final Duration initialBackoff;
  private final Duration maxBackoff;
  private final BiConsumer<M, Exception> deadLetterHandler;
  private final BackoffWaiter backoffWaiter;
  private final Logger logger;

  /**
   * Sleeps between two attempts, in short slices so that the wait ends promptly once {@code
   * shouldStop} reports {@code true} or the thread is interrupted.
   */
  HandlerRetrier(
      int maxRetries,
      Duration initialBackoff,
      Duration maxBackoff,
      BiConsumer<M, Exception> deadLetterHandler,
      BooleanSupplier shouldStop,
      Logger logger) {
    this(
        maxRetries,
        initialBackoff,
        maxBackoff,
        deadLetterHandler,
        sleeping(Objects.requireNonNull(shouldStop, "shouldStop must not be null")),
        logger);
  }

  /** Spends the time between two attempts as the given waiter decides. */
  HandlerRetrier(
      int maxRetries,
      Duration initialBackoff,
      Duration maxBackoff,
      BiConsumer<M, Exception> deadLetterHandler,
      BackoffWaiter backoffWaiter,
      Logger logger) {
    if (maxRetries < 0) {
      throw new IllegalArgumentException("maxRetries must not be negative: " + maxRetries);
    }
    Objects.requireNonNull(initialBackoff, "initialBackoff must not be null");
    Objects.requireNonNull(maxBackoff, "maxBackoff must not be null");
    if (initialBackoff.isNegative()) {
      throw new IllegalArgumentException("initialBackoff must not be negative: " + initialBackoff);
    }
    if (maxBackoff.compareTo(initialBackoff) < 0) {
      throw new IllegalArgumentException(
          "maxBackoff ("
              + maxBackoff
              + ") must not be less than the initial backoff ("
              + initialBackoff
              + ")");
    }
    this.maxRetries = maxRetries;
    this.initialBackoff = initialBackoff;
    this.maxBackoff = maxBackoff;
    this.deadLetterHandler =
        Objects.requireNonNull(deadLetterHandler, "deadLetterHandler must not be null");
    this.backoffWaiter = Objects.requireNonNull(backoffWaiter, "backoffWaiter must not be null");
    this.logger = Objects.requireNonNull(logger, "logger must not be null");
  }

  static <M> BiConsumer<M, Exception> noOpDeadLetterHandler() {
    return (message, exception) -> {};
  }

  /** The default upper bound, raised when the initial backoff is already longer than it. */
  static Duration defaultMaxBackoffFor(Duration initialBackoff) {
    return initialBackoff.compareTo(DEFAULT_MAX_BACKOFF) > 0 ? initialBackoff : DEFAULT_MAX_BACKOFF;
  }

  /**
   * Returns true when the broker record has been settled, including a direct handler's final ACK.
   */
  boolean deliver(
      MessageController<Delivery<M>> controller,
      M message,
      String identity,
      Runnable acknowledge,
      Delivery.OnExhaustion onExhaustion) {
    Outcome outcome =
        execute(
            data -> attemptDelivery(controller, data, identity, acknowledge), message, identity);
    if (outcome == Outcome.DEAD_LETTERED && onExhaustion == Delivery.OnExhaustion.ACKNOWLEDGE) {
      acknowledge.run();
      return true;
    }
    return outcome == Outcome.SUCCEEDED;
  }

  private void attemptDelivery(
      MessageController<Delivery<M>> controller, M message, String identity, Runnable acknowledge) {
    // A retry gets a fresh decision. Only the consumer can requeue the original broker record.
    var delivery = new Delivery<>(message, acknowledge, () -> {});
    try (delivery) {
      controller.execute(delivery);
    } catch (RuntimeException failure) {
      if (!delivery.isAcknowledged()) {
        throw failure;
      }
      logger.log(Level.ERROR, "Handler failed after ACK for " + identity, failure);
      return;
    }
    if (!delivery.isAcknowledged()) {
      throw new MessageControllerException("Delivery was not acknowledged: " + identity);
    }
  }

  /**
   * Calls the controller with the message, retrying on failure.
   *
   * @param messageIdentity broker-specific identity of the message, used in logs only
   */
  Outcome execute(MessageController<M> controller, M message, String messageIdentity) {
    int attempt = 0;
    while (true) {
      attempt++;
      try {
        controller.execute(message);
        return Outcome.SUCCEEDED;
      } catch (Exception e) {
        String failure =
            "Handler failed for %s of type %s on attempt %d of %d"
                .formatted(messageIdentity, typeOf(message), attempt, maxRetries + 1L);
        if (attempt > maxRetries) {
          logger.log(Level.ERROR, failure + ", passing to the dead-letter handler", e);
          callDeadLetterHandler(message, messageIdentity, e);
          return Outcome.DEAD_LETTERED;
        }
        Duration backoff = backoffBeforeRetry(attempt);
        logger.log(Level.WARNING, failure + ", retrying in " + backoff.toMillis() + " ms", e);
        if (!backoffWaiter.await(backoff)) {
          logger.log(Level.INFO, "Stopped retrying " + messageIdentity);
          return Outcome.ABORTED;
        }
      }
    }
  }

  /**
   * Wait before the given retry (1 = first retry): initialBackoff * 2^(retry - 1), capped at
   * maxBackoff.
   */
  Duration backoffBeforeRetry(int retry) {
    Duration backoff = initialBackoff;
    for (int i = 1; i < retry && backoff.compareTo(maxBackoff) < 0; i++) {
      backoff = backoff.multipliedBy(2);
    }
    return backoff.compareTo(maxBackoff) > 0 ? maxBackoff : backoff;
  }

  private void callDeadLetterHandler(M message, String messageIdentity, Exception cause) {
    try {
      deadLetterHandler.accept(message, cause);
    } catch (Exception e) {
      logger.log(Level.ERROR, "Dead-letter handler failed for " + messageIdentity, e);
    }
  }

  private static BackoffWaiter sleeping(BooleanSupplier shouldStop) {
    return backoff -> {
      long deadline = System.nanoTime() + backoff.toNanos();
      try {
        while (true) {
          if (shouldStop.getAsBoolean() || Thread.currentThread().isInterrupted()) {
            return false;
          }
          long remainingMillis = (deadline - System.nanoTime()) / 1_000_000;
          if (remainingMillis <= 0) {
            return true;
          }
          Thread.sleep(Math.min(remainingMillis, SLEEP_SLICE_MILLIS));
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        return false;
      }
    };
  }

  private static String typeOf(Object message) {
    return Objects.isNull(message) ? "null" : message.getClass().getName();
  }
}
