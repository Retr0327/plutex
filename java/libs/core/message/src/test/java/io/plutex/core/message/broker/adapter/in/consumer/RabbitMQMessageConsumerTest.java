package io.plutex.core.message.broker.adapter.in.consumer;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.plutex.core.common.json.Json;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.broker.adapter.in.consumer.support.RabbitMQDriver;
import io.plutex.core.message.broker.adapter.in.consumer.support.RecordingHandler;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("integration")
class RabbitMQMessageConsumerTest {
  @RegisterExtension
  final RabbitMQDriver broker = new RabbitMQDriver();

  @Test
  void should_forward_an_event_from_RabbitMQ_to_acl_consumer() throws Exception {
    var event = orderCreated("order-1");
    var received = new CopyOnWriteArrayList<String>();

    try (var consumer = broker.subscribe(broker.configuration(String.class, received::add))) {
      broker.publish(Json.asString(event));
      await().untilAsserted(() -> assertEquals(1, received.size()));
      assertEquals(event, Json.readValue(received.getFirst(), DomainEventData.class));
    }
    assertEquals(0, broker.waitingMessageCount());
  }

  @Test
  void should_resend_an_event_after_crash() throws Exception {
    var first = Json.asString(orderCreated("order-1"));
    var second = Json.asString(orderCreated("order-2"));
    var third = Json.asString(orderCreated("order-3"));
    var failing = RecordingHandler.alwaysFailing(second);

    try (var consumer = broker.subscribe(broker.configuration(String.class, failing::handle))) {
      broker.publish(first, second, third);
      await().until(() -> failing.failureCount() > 0);
      assertEquals(List.of(first), failing.successes());
    }

    await().untilAsserted(() -> assertEquals(2, broker.waitingMessageCount()));
    var received = new CopyOnWriteArrayList<String>();
    try (var replacement = broker.subscribe(broker.configuration(String.class, received::add))) {
      await().untilAsserted(() -> assertEquals(List.of(second, third), received));
    }
    assertEquals(0, broker.waitingMessageCount());
  }

  private DomainEventData orderCreated(String orderId) {
    return new DomainEventData(
        UUID.randomUUID(),
        "OrderCreated",
        "application/json",
        Json.asBytes(Map.of("orderId", orderId)),
        Json.asBytes(Map.of("source", "billing")));
  }
}
