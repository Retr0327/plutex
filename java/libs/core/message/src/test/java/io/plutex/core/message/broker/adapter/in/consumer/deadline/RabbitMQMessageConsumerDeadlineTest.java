package io.plutex.core.message.broker.adapter.in.consumer.deadline;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.message.broker.adapter.in.consumer.support.RabbitMQDriver;
import io.plutex.core.message.broker.adapter.in.consumer.support.RecordingHandler;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("integration")
class RabbitMQMessageConsumerDeadlineTest {
  // The 11 backoffs add up to 8.5 s, well beyond the 2 s ACK timeout plus a 1 s broker tick.
  private static final int MAX_RETRIES = 11;
  private final List<String> deadLetters = new CopyOnWriteArrayList<>();

  @RegisterExtension
  final RabbitMQDriver broker = new RabbitMQDriver(Duration.ofSeconds(2));

  @Test
  void
      retries_that_outlast_the_acknowledgement_deadline_are_cut_short_and_the_message_stays_with_the_broker()
          throws Exception {
    broker.publish("m0", "m1");

    consumeUntilTimeout(RecordingHandler.alwaysFailing("m0"), true);
    consumeUntilTimeout(RecordingHandler.alwaysFailing("m0"), false);

    assertTrue(deadLetters.isEmpty());
    assertEquals(3, broker.waitingMessageCount());
  }

  private void consumeUntilTimeout(RecordingHandler handler, boolean publishAfterTimeout)
      throws Exception {
    var settings =
        broker
            .configuration(String.class, handler::handle)
            .withMaxRetries(MAX_RETRIES)
            .withMaxBackoff(Duration.ofSeconds(1))
            .withDeadLetterHandler((message, cause) -> deadLetters.add(message));

    try (var consumer = broker.subscribe(settings)) {
      // A fresh handler proves the replacement also received m0.
      await().until(() -> handler.failureCount() > 0);
      await()
          .atMost(Duration.ofSeconds(15))
          .untilAsserted(() -> assertEquals(0, broker.subscribedConsumerCount()));
      if (publishAfterTimeout) {
        broker.publish("m2");
      }

      int attempts = handler.failureCount();
      assertTrue(attempts < MAX_RETRIES + 1, "consumer exhausted its retries before timeout");
      // Observe for longer than the longest retry interval while the consumer is still open.
      await()
          .during(Duration.ofMillis(1500))
          .atMost(Duration.ofSeconds(4))
          .untilAsserted(
              () -> {
                assertEquals(attempts, handler.failureCount());
                assertEquals(List.of(), handler.successes(), "only m0 should reach the handler");
                assertTrue(deadLetters.isEmpty());
                assertEquals(0, broker.subscribedConsumerCount());
                assertEquals(3, broker.waitingMessageCount());
              });
    }
  }
}
