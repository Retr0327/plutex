package io.plutex.core.message.broker.adapter.in.consumer.brokerfailure;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.message.broker.adapter.in.consumer.support.RabbitMQDriver;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("integration")
class RabbitMQMessageConsumerBrokerFailureTest {
  private record ProbeMessage(String id) {}

  @RegisterExtension
  final RabbitMQDriver broker = new RabbitMQDriver();

  @Test
  void a_message_that_cannot_be_deserialized_is_rejected_and_consumption_continues()
      throws Exception {
    var handled = new CopyOnWriteArrayList<String>();
    var deadLetters = new CopyOnWriteArrayList<ProbeMessage>();
    var settings =
        broker
            .configuration(ProbeMessage.class, message -> handled.add(message.id()))
            .withMaxRetries(5)
            .withDeadLetterHandler((message, cause) -> deadLetters.add(message));

    broker.publish("{\"id\":\"m0\"}", "this is not json {", "{\"id\":\"m2\"}", "{\"id\":\"m3\"}");
    try (var consumer = broker.subscribe(settings)) {
      await().untilAsserted(() -> assertEquals(List.of("m0", "m2", "m3"), handled));
      assertEquals(1, broker.subscribedConsumerCount());
      assertTrue(deadLetters.isEmpty());
    }

    assertEquals(0, broker.waitingMessageCount());
  }
}
