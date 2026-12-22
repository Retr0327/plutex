package io.plutex.core.message.broker.adapter.in.consumer.handlerfailure;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.message.broker.adapter.in.consumer.support.RecordingHandler;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

/** The same ordering, retry and shutdown contract for each broker and schema. */
abstract class HandlerFailureTemplate {
  private record DeadLetter(String id, Exception cause) {}

  record RetryPlan(int maxRetries, Duration maxBackoff) {}

  private final List<DeadLetter> deadLetters = new CopyOnWriteArrayList<>();

  abstract void publish(String... ids) throws Exception;

  private AutoCloseable startConsumer(RecordingHandler handler) throws Exception {
    return startConsumer(handler, null);
  }

  // Without a custom plan, keep the defaults including the no-op dead-letter handler.
  abstract AutoCloseable startConsumer(RecordingHandler handler, RetryPlan plan) throws Exception;

  final void deadLetter(String id, Exception cause) {
    deadLetters.add(new DeadLetter(id, cause));
  }

  private void awaitSuccesses(RecordingHandler handler, String... ids) {
    // Keep observing past the next poll so that an immediate redelivery fails the scenario.
    await()
        .during(Duration.ofMillis(250))
        .untilAsserted(() -> assertEquals(List.of(ids), handler.successes()));
  }

  @Test
  void a_failing_message_in_the_middle_of_a_batch_is_retried_before_the_rest_of_the_batch()
      throws Exception {
    var handler = RecordingHandler.failingTimes("m1", 2);
    publish("m0", "m1", "m2", "m3");

    try (var consumer = startConsumer(handler)) {
      awaitSuccesses(handler, "m0", "m1", "m2", "m3");
      assertEquals(List.of("m0", "m1", "m1", "m1", "m2", "m3"), handler.calls());
    }
  }

  @Test
  void a_message_that_keeps_failing_at_the_end_of_a_batch_is_retried_without_a_busy_loop()
      throws Exception {
    var handler = RecordingHandler.alwaysFailing("m3");
    publish("m0", "m1", "m2", "m3");

    try (var consumer = startConsumer(handler)) {
      await().until(() -> handler.failureCount() >= 2);
      publish("m4");
      awaitSuccesses(handler, "m0", "m1", "m2", "m4");

      // The shortest initial backoff across the drivers is 50 ms.
      assertTrue(
          handler.firstRetryDelay().toMillis() >= 40,
          "retry delay was " + handler.firstRetryDelay());
      assertEquals(
          List.of("m0", "m1", "m2", "m3", "m3", "m3", "m3", "m3", "m3", "m4"), handler.calls());
    }
  }

  @Test
  void a_message_that_exhausts_its_retries_is_dead_lettered_once_and_the_rest_is_handled_in_order()
      throws Exception {
    var handler = RecordingHandler.alwaysFailing("m1");
    publish("m0", "m1", "m2", "m3");

    try (var consumer = startConsumer(handler, new RetryPlan(2, Duration.ofSeconds(1)))) {
      awaitSuccesses(handler, "m0", "m2", "m3");
      assertEquals(List.of("m0", "m1", "m1", "m1", "m2", "m3"), handler.calls());
      assertEquals(List.of(new DeadLetter("m1", handler.lastFailure())), deadLetters);
    }
  }

  @Test
  void
      without_a_dead_letter_handler_a_message_that_keeps_failing_is_skipped_after_the_default_retries()
          throws Exception {
    var handler = RecordingHandler.alwaysFailing("m1");
    publish("m0", "m1", "m2");

    try (var consumer = startConsumer(handler)) {
      awaitSuccesses(handler, "m0", "m2");
      assertEquals(List.of("m0", "m1", "m1", "m1", "m1", "m1", "m1", "m2"), handler.calls());
    }
  }

  @Test
  void closing_the_consumer_during_a_retry_backoff_stops_it_promptly_without_dead_lettering()
      throws Exception {
    var handler = RecordingHandler.alwaysFailing("m0");
    publish("m0", "m1");
    var plan = new RetryPlan(1000, Duration.ofSeconds(2));

    long start;
    try (var consumer = startConsumer(handler, plan)) {
      await().until(() -> handler.failureCount() >= 3);
      start = System.nanoTime();
    }
    assertTrue(Duration.ofNanos(System.nanoTime() - start).toSeconds() < 10);
    var stopped = handler.calls();
    await()
        .during(plan.maxBackoff().plusMillis(100))
        .untilAsserted(
            () -> {
              assertEquals(stopped, handler.calls());
              assertTrue(handler.successes().isEmpty());
              assertTrue(deadLetters.isEmpty());
            });
  }
}
