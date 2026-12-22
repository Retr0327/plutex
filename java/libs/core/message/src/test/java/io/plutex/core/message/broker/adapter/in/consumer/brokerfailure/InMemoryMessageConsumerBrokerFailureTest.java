package io.plutex.core.message.broker.adapter.in.consumer.brokerfailure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.in.consumer.support.WeakSchema;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

class InMemoryMessageConsumerBrokerFailureTest {
  private final List<String> handled = new ArrayList<>();
  private final List<String> deadLetters = new ArrayList<>();

  @Test
  void a_poll_failure_is_not_retried_and_stops_the_consumer() throws Exception {
    InMemoryConsumer<String> source = mock();
    var failure = new IllegalStateException("broker is unavailable");
    when(source.size()).thenReturn(1);
    when(source.poll(0, 1)).thenThrow(failure);
    var settings =
        ConsumerConfiguration.of(source, handled::add, String.class)
            .withDeadLetterHandler((message, cause) -> deadLetters.add(message));

    try (var consumer = new InMemoryMessageConsumer<>(settings)) {
      assertSame(failure, runUntilFailure(consumer));
      verify(source).poll(0, 1);
      assertEquals(0, consumer.getCurrentIndex());
      assertTrue(handled.isEmpty());
      assertTrue(deadLetters.isEmpty());
    }
  }

  @Test
  void an_unparsable_weak_schema_message_stops_the_consumer_without_advancing_its_index()
      throws Exception {
    var broker = new InMemoryMessageBroker<String>();
    broker.post("{\"payload\":{\"id\":\"m0\"}}");
    broker.post("this is not json {");
    broker.post("{\"payload\":{\"id\":\"m2\"}}");
    var settings =
        WeakSchema.configuration(broker, handled::add)
            .withDeadLetterHandler((message, cause) -> deadLetters.add(message));

    try (var consumer = new InMemoryMessageConsumer<>(settings)) {
      assertInstanceOf(JacksonException.class, runUntilFailure(consumer));
      assertEquals(List.of("{\"id\":\"m0\"}"), handled);
      assertEquals(1, consumer.getCurrentIndex());
      assertTrue(deadLetters.isEmpty());
    }
  }

  private Throwable runUntilFailure(InMemoryMessageConsumer<?, ?> consumer) throws Exception {
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      var task = executor.submit(consumer);
      try {
        return assertThrows(ExecutionException.class, () -> task.get(3, TimeUnit.SECONDS))
            .getCause();
      } finally {
        task.cancel(true);
      }
    }
  }
}
