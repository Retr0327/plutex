package io.plutex.core.message.broker.adapter.in.consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import java.time.Duration;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

class ConsumerConfigurationTest {
  private final InMemoryMessageConsumer.ConsumerConfiguration<String, String> inMemory =
      InMemoryMessageConsumer.ConsumerConfiguration.of(
          new InMemoryConsumer<>(new InMemoryMessageBroker<>()), message -> {}, String.class);

  private final RabbitMQMessageConsumer.ConsumerConfiguration<String> rabbit =
      RabbitMQMessageConsumer.ConsumerConfiguration.of(
          message -> {}, "localhost", 5672, "queue", String.class);

  @Test
  void
      every_configuration_defaults_to_5_retries_10_seconds_and_a_dead_letter_handler_that_does_nothing() {
    assertEquals(20, inMemory.maxPollRecords());
    assertEquals(Duration.ofMillis(100), inMemory.pollTimeout());
    assertEquals(5, inMemory.maxRetries());
    assertEquals(Duration.ofSeconds(10), inMemory.maxBackoff());
    assertNotNull(inMemory.deadLetterHandler());
    assertEquals(5, rabbit.maxRetries());
    assertEquals(Duration.ofSeconds(10), rabbit.maxBackoff());
    assertNotNull(rabbit.deadLetterHandler());
  }

  @Test
  void a_with_method_returns_a_copy_with_one_setting_changed() {
    BiConsumer<String, Exception> handler = (message, cause) -> {};
    var changed =
        rabbit
            .withMaxRetries(2)
            .withMaxBackoff(Duration.ofSeconds(1))
            .withDeadLetterHandler(handler);

    assertEquals(2, changed.maxRetries());
    assertEquals(Duration.ofSeconds(1), changed.maxBackoff());
    assertSame(handler, changed.deadLetterHandler());
    assertSame(rabbit.messageController(), changed.messageController());
    assertSame(rabbit.connectionFactory(), changed.connectionFactory());
    assertEquals("localhost", changed.connectionFactory().getHost());
    assertEquals(5672, changed.connectionFactory().getPort());
    assertEquals("queue", changed.queueName());
    assertEquals(String.class, changed.messageClass());
    assertEquals(rabbit.onExhaustion(), changed.onExhaustion());

    assertEquals(5, rabbit.maxRetries());
    assertEquals(Duration.ofSeconds(10), rabbit.maxBackoff());
    assertNotSame(handler, rabbit.deadLetterHandler());
  }

  @Test
  void an_in_memory_poll_timeout_longer_than_the_maximum_backoff_raises_the_maximum_backoff() {
    var longer = inMemory.withPollTimeout(Duration.ofSeconds(30));
    assertEquals(Duration.ofSeconds(30), longer.pollTimeout());
    assertEquals(Duration.ofSeconds(30), longer.maxBackoff());

    var shorter = inMemory.withPollTimeout(Duration.ofMillis(50));
    assertEquals(Duration.ofMillis(50), shorter.pollTimeout());
    assertEquals(Duration.ofSeconds(10), shorter.maxBackoff());
  }

  @Test
  void a_maximum_backoff_below_the_poll_timeout_is_rejected_when_the_configuration_is_created() {
    assertThrows(
        IllegalArgumentException.class, () -> inMemory.withMaxBackoff(Duration.ofMillis(10)));
  }
}
