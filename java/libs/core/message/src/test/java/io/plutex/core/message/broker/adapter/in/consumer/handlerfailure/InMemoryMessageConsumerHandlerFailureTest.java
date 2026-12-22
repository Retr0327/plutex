package io.plutex.core.message.broker.adapter.in.consumer.handlerfailure;

import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.in.consumer.handlerfailure.InMemoryMessageConsumerHandlerFailureTest.ProbeMessage;
import io.plutex.core.message.controller.adapter.in.MessageController;

class InMemoryMessageConsumerHandlerFailureTest
    extends ActiveConsumerHandlerFailureTemplate<ProbeMessage> {
  record ProbeMessage(String id) {}

  @Override
  ProbeMessage message(String id) {
    return new ProbeMessage(id);
  }

  @Override
  String idOf(ProbeMessage message) {
    return message.id();
  }

  @Override
  ConsumerConfiguration<ProbeMessage, ProbeMessage> configuration(
      MessageController<ProbeMessage> controller) {
    return ConsumerConfiguration.of(new InMemoryConsumer<>(broker), controller, ProbeMessage.class);
  }
}
