package io.plutex.core.message.broker.adapter.in.consumer.handlerfailure;

import io.plutex.core.common.json.Json;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.in.consumer.support.WeakSchema;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.util.Map;

class InMemoryWeakSchemaMessageConsumerHandlerFailureTest
    extends ActiveConsumerHandlerFailureTemplate<String> {
  @Override
  String message(String id) {
    return Json.asString(Map.of("payload", Map.of("id", id)));
  }

  @Override
  String idOf(String payload) {
    return Json.readTree(payload).at("/id").asString();
  }

  @Override
  ConsumerConfiguration<String, String> configuration(MessageController<String> controller) {
    return WeakSchema.configuration(broker, controller);
  }
}
