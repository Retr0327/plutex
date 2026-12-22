package io.plutex.core.message.broker.adapter.in.consumer;

import static java.lang.System.Logger.Level.ERROR;
import static java.lang.System.Logger.Level.WARNING;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.message.broker.adapter.in.consumer.HandlerRetrier.Outcome;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.lang.System.Logger;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class HandlerRetrierTest {
  private final RecordingLogger log = new RecordingLogger();
  private final AtomicBoolean closed = new AtomicBoolean();
  private final List<DeadLetter> deadLetters = new ArrayList<>();
  private int calls;

  private HandlerRetrier<String> retrier(int retries, Duration initial, Duration maximum) {
    return new HandlerRetrier<>(retries, initial, maximum, this::deadLetter, closed::get, log);
  }

  private void deadLetter(String message, Exception cause) {
    deadLetters.add(new DeadLetter(message, cause));
  }

  private MessageController<String> failingTimes(int failures) {
    return message -> {
      if (++calls <= failures) {
        throw new IllegalStateException("handler failed on attempt " + calls);
      }
    };
  }

  @Test
  void a_message_that_succeeds_is_handled_once_without_logs_or_dead_lettering() {
    var retrier = retrier(5, Duration.ofMillis(1), Duration.ofMillis(10));

    assertEquals(Outcome.SUCCEEDED, retrier.execute(failingTimes(0), "m1", "index=0"));
    assertEquals(1, calls);
    assertTrue(log.entries.isEmpty());
    assertTrue(deadLetters.isEmpty());
  }

  @Test
  void a_message_that_fails_twice_is_retried_until_it_succeeds_with_a_warning_per_failure() {
    var retrier = retrier(5, Duration.ofMillis(1), Duration.ofMillis(10));

    assertEquals(Outcome.SUCCEEDED, retrier.execute(failingTimes(2), "private-payload", "index=7"));
    assertEquals(3, calls);
    assertTrue(deadLetters.isEmpty());
    assertEquals(List.of(WARNING, WARNING), log.levels());
    for (int i = 0; i < log.entries.size(); i++) {
      var entry = log.entries.get(i);
      assertTrue(entry.message().contains("index=7"));
      assertTrue(entry.message().contains(String.class.getName()));
      assertTrue(entry.message().contains("attempt " + (i + 1)));
      assertFalse(entry.message().contains("private-payload"));
      assertInstanceOf(IllegalStateException.class, entry.cause());
    }
  }

  @Test
  void a_message_that_exhausts_its_retries_is_logged_as_an_error_and_dead_lettered_once() {
    var retrier = retrier(2, Duration.ofMillis(1), Duration.ofMillis(10));

    assertEquals(Outcome.DEAD_LETTERED, retrier.execute(failingTimes(3), "m1", "orders-0@42"));
    assertEquals(3, calls);
    assertEquals(List.of(WARNING, WARNING, ERROR), log.levels());
    var last = log.entries.getLast();
    assertTrue(last.message().contains("orders-0@42"));
    assertInstanceOf(IllegalStateException.class, last.cause());
    assertEquals("handler failed on attempt 3", last.cause().getMessage());
    assertEquals(1, deadLetters.size());
    assertEquals("m1", deadLetters.getFirst().message());
    assertSame(last.cause(), deadLetters.getFirst().cause());
  }

  @Test
  void with_zero_retries_the_first_failure_is_dead_lettered() {
    var retrier = retrier(0, Duration.ofMillis(1), Duration.ofMillis(10));

    assertEquals(Outcome.DEAD_LETTERED, retrier.execute(failingTimes(1), "m1", "index=0"));
    assertEquals(1, calls);
    assertEquals(List.of(ERROR), log.levels());
    assertEquals(List.of("m1"), deadLetters.stream().map(DeadLetter::message).toList());
  }

  @Test
  void a_failing_dead_letter_handler_is_logged_and_the_message_is_still_given_up() {
    var broken = new UnsupportedOperationException("dead-letter handler is broken");
    var retrier =
        new HandlerRetrier<String>(
            0,
            Duration.ofMillis(1),
            Duration.ofMillis(10),
            (message, cause) -> {
              throw broken;
            },
            closed::get,
            log);

    assertEquals(Outcome.DEAD_LETTERED, retrier.execute(failingTimes(1), "m1", "index=3"));
    assertEquals(List.of(ERROR, ERROR), log.levels());
    assertTrue(log.entries.getLast().message().contains("index=3"));
    assertSame(broken, log.entries.getLast().cause());
  }

  @Test
  void the_backoff_doubles_from_the_initial_backoff_up_to_the_maximum() {
    var retrier = retrier(20, Duration.ofMillis(100), Duration.ofSeconds(10));

    assertEquals(Duration.ofMillis(100), retrier.backoffBeforeRetry(1));
    assertEquals(Duration.ofMillis(200), retrier.backoffBeforeRetry(2));
    assertEquals(Duration.ofMillis(400), retrier.backoffBeforeRetry(3));
    assertEquals(Duration.ofMillis(800), retrier.backoffBeforeRetry(4));
    assertEquals(Duration.ofMillis(1600), retrier.backoffBeforeRetry(5));
    assertEquals(Duration.ofMillis(6400), retrier.backoffBeforeRetry(7));
    assertEquals(Duration.ofSeconds(10), retrier.backoffBeforeRetry(8));
    assertEquals(Duration.ofSeconds(10), retrier.backoffBeforeRetry(1000));
  }

  @Test
  void the_retrier_really_waits_between_two_attempts() {
    var retrier = retrier(3, Duration.ofMillis(40), Duration.ofMillis(80));

    long start = System.nanoTime();
    retrier.execute(failingTimes(4), "m1", "index=0");
    var elapsed = Duration.ofNanos(System.nanoTime() - start);

    assertEquals(4, calls);
    // 40 + 80 + 80 ms, allowing for timer granularity.
    assertTrue(elapsed.toMillis() >= 180, "total backoff was " + elapsed);
  }

  @Test
  void an_injected_waiter_is_given_the_backoff_of_every_retry_instead_of_sleeping() {
    var waits = new ArrayList<Duration>();
    var retrier =
        new HandlerRetrier<String>(
            3, Duration.ofSeconds(10), Duration.ofSeconds(30), this::deadLetter, waits::add, log);

    var outcome =
        assertTimeout(
            Duration.ofSeconds(5), () -> retrier.execute(failingTimes(4), "m1", "index=0"));

    assertEquals(Outcome.DEAD_LETTERED, outcome);
    assertEquals(4, calls);
    assertEquals(
        List.of(Duration.ofSeconds(10), Duration.ofSeconds(20), Duration.ofSeconds(30)), waits);
  }

  @Test
  void closing_the_consumer_during_the_backoff_aborts_the_retries_without_dead_lettering()
      throws Exception {
    var result = abortDuringBackoff(thread -> closed.set(true));

    assertEquals(Outcome.ABORTED, result.outcome());
    assertFalse(result.interrupted());
    assertEquals(1, calls);
    assertTrue(deadLetters.isEmpty());
  }

  @Test
  void interrupting_the_thread_during_the_backoff_aborts_the_retries_and_keeps_the_interrupt_flag()
      throws Exception {
    var result = abortDuringBackoff(Thread::interrupt);

    assertEquals(Outcome.ABORTED, result.outcome());
    assertTrue(result.interrupted());
    assertEquals(1, calls);
    assertTrue(deadLetters.isEmpty());
  }

  private AttemptResult abortDuringBackoff(Consumer<Thread> abort) throws Exception {
    var retrier = retrier(5, Duration.ofSeconds(30), Duration.ofSeconds(30));
    var task =
        new FutureTask<>(
            () -> {
              var outcome = retrier.execute(failingTimes(6), "m1", "index=0");
              return new AttemptResult(outcome, Thread.currentThread().isInterrupted());
            });
    var thread = Thread.ofPlatform().daemon().start(task);
    try {
      await()
          .atMost(Duration.ofSeconds(3))
          .until(() -> thread.getState() == Thread.State.TIMED_WAITING);
      abort.accept(thread);
      assertTrue(thread.join(Duration.ofSeconds(2)), "backoff did not stop");
      return task.get();
    } finally {
      task.cancel(true);
    }
  }

  @Test
  void an_injected_waiter_that_refuses_to_retry_aborts_the_retries_without_dead_lettering() {
    var retrier =
        new HandlerRetrier<String>(
            5,
            Duration.ofMillis(1),
            Duration.ofMillis(10),
            this::deadLetter,
            backoff -> false,
            log);

    assertEquals(Outcome.ABORTED, retrier.execute(failingTimes(6), "m1", "index=0"));
    assertEquals(1, calls);
    assertTrue(deadLetters.isEmpty());
  }

  @Test
  void invalid_settings_are_rejected_at_construction() {
    var initial = Duration.ofMillis(1);
    var maximum = Duration.ofMillis(10);

    assertThrows(IllegalArgumentException.class, () -> retrier(-1, initial, maximum));
    assertThrows(IllegalArgumentException.class, () -> retrier(1, Duration.ofMillis(20), maximum));
    assertThrows(IllegalArgumentException.class, () -> retrier(1, Duration.ofMillis(-1), maximum));
    assertThrows(NullPointerException.class, () -> retrier(1, initial, null));
    assertThrows(
        NullPointerException.class,
        () -> new HandlerRetrier<String>(1, initial, maximum, null, closed::get, log));
  }

  @Test
  void the_defaults_are_5_retries_and_10_seconds_widened_for_a_longer_initial_backoff() {
    assertEquals(5, HandlerRetrier.DEFAULT_MAX_RETRIES);
    assertEquals(Duration.ofSeconds(10), HandlerRetrier.DEFAULT_MAX_BACKOFF);
    assertEquals(
        Duration.ofSeconds(10), HandlerRetrier.defaultMaxBackoffFor(Duration.ofMillis(100)));
    assertEquals(
        Duration.ofSeconds(30), HandlerRetrier.defaultMaxBackoffFor(Duration.ofSeconds(30)));
  }

  private record AttemptResult(Outcome outcome, boolean interrupted) {}

  private record DeadLetter(String message, Exception cause) {}

  private record LogEntry(Logger.Level level, String message, Throwable cause) {}

  private static final class RecordingLogger implements Logger {
    private final List<LogEntry> entries = new ArrayList<>();

    List<Level> levels() {
      return entries.stream().map(LogEntry::level).toList();
    }

    @Override
    public String getName() {
      return "recording-logger";
    }

    @Override
    public boolean isLoggable(Level level) {
      return true;
    }

    @Override
    public void log(Level level, ResourceBundle bundle, String message, Throwable cause) {
      entries.add(new LogEntry(level, message, cause));
    }

    @Override
    public void log(Level level, ResourceBundle bundle, String message, Object... args) {
      entries.add(new LogEntry(level, message, null));
    }
  }
}
