package io.plutex.core.message.broker.adapter.in.consumer;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.plutex.core.common.json.Json;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.in.consumer.support.ActiveConsumerRunner;
import io.plutex.core.message.broker.adapter.in.consumer.support.WeakSchema;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

class InMemoryMessageConsumerTest {
  private record OrderCreated(String orderId, String customerId) {}

  private record EventEnvelope(UUID id, Instant occurredOn, OrderCreated payload) {}

  private final EventEnvelope event =
      new EventEnvelope(
          UUID.randomUUID(), Instant.now(), new OrderCreated("order-1", "customer-1"));

  @Test
  void consumer_should_receive_strong_schema_message_when_posted_to_broker() throws Exception {
    var broker = new InMemoryMessageBroker<EventEnvelope>();
    var received = new CopyOnWriteArrayList<EventEnvelope>();
    var consumer =
        new InMemoryMessageConsumer<>(
            ConsumerConfiguration.of(
                new InMemoryConsumer<>(broker), received::add, EventEnvelope.class));

    try (var runner = new ActiveConsumerRunner(consumer)) {
      broker.post(event);
      await().untilAsserted(() -> assertEquals(1, consumer.getCurrentIndex()));
      assertEquals(List.of(event), received);
    }
  }

  @Test
  void consumer_should_receive_weak_schema_message_when_posted_to_broker() throws Exception {
    var broker = new InMemoryMessageBroker<String>();
    var received = new CopyOnWriteArrayList<String>();
    var consumer = new InMemoryMessageConsumer<>(WeakSchema.configuration(broker, received::add));

    try (var runner = new ActiveConsumerRunner(consumer)) {
      broker.post(Json.asString(event));
      await().untilAsserted(() -> assertEquals(1, consumer.getCurrentIndex()));
      assertEquals(List.of(Json.asString(event.payload())), received);
    }
  }
}
