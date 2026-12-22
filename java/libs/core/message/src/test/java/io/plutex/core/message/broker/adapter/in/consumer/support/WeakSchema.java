package io.plutex.core.message.broker.adapter.in.consumer.support;

import io.plutex.core.common.json.Json;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import io.plutex.core.message.controller.adapter.in.MessageController;

/**
 * The test supplies the envelope decoder. A direct handler still advances past exhausted messages.
 */
public final class WeakSchema {
  private WeakSchema() {}

  public static ConsumerConfiguration<String, String> configuration(
      InMemoryMessageBroker<String> broker, MessageController<String> controller) {
    var direct = ConsumerConfiguration.of(new InMemoryConsumer<>(broker), controller, String.class);
    return new ConsumerConfiguration<>(
        direct.consumer(),
        direct.matches(),
        raw -> Json.readTree(raw).at("/payload").toString(),
        direct.messageController(),
        direct.maxPollRecords(),
        direct.pollTimeout(),
        direct.maxRetries(),
        direct.maxBackoff(),
        direct.deadLetterHandler(),
        direct.onExhaustion());
  }
}
