package io.plutex.core.message.broker.adapter.in.consumer.deadline;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.in.consumer.support.ActiveConsumerRunner;
import io.plutex.core.message.broker.adapter.in.consumer.support.RecordingHandler;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class InMemoryMessageConsumerDeadlineTest {
  private record ProbeMessage(String id) {}

  @Test
  void long_retries_run_to_their_end_and_the_consumer_keeps_consuming() throws Exception {
    var broker = new InMemoryMessageBroker<ProbeMessage>();
    var handler = RecordingHandler.alwaysFailing("m0");
    var deadLetters = new CopyOnWriteArrayList<String>();
    var settings =
        ConsumerConfiguration.of(
                new InMemoryConsumer<>(broker),
                message -> handler.handle(message.id()),
                ProbeMessage.class)
            .withMaxRetries(6)
            .withMaxBackoff(Duration.ofSeconds(1))
            .withDeadLetterHandler((message, cause) -> deadLetters.add(message.id()));
    var consumer = new InMemoryMessageConsumer<>(settings);

    broker.post(new ProbeMessage("m0"));
    broker.post(new ProbeMessage("m1"));
    try (var runner = new ActiveConsumerRunner(consumer)) {
      await().untilAsserted(() -> assertEquals(2, consumer.getCurrentIndex()));
      assertEquals(7, handler.failureCount());
      assertEquals(List.of("m0"), deadLetters);
      assertEquals(List.of("m1"), handler.successes());

      broker.post(new ProbeMessage("m2"));
      await().untilAsserted(() -> assertEquals(3, consumer.getCurrentIndex()));
      assertTrue(runner.isConsuming());
      assertEquals(7, handler.failureCount());
      assertEquals(List.of("m0"), deadLetters);
      assertEquals(List.of("m1", "m2"), handler.successes());
    }
  }
}
