package io.plutex.core.message.broker.adapter.in.consumer.handlerfailure;

import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.in.consumer.support.ActiveConsumerRunner;
import io.plutex.core.message.broker.adapter.in.consumer.support.RecordingHandler;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import io.plutex.core.message.controller.adapter.in.MessageController;
import java.time.Duration;
import java.util.Objects;

abstract class ActiveConsumerHandlerFailureTemplate<M> extends HandlerFailureTemplate {
  final InMemoryMessageBroker<M> broker = new InMemoryMessageBroker<>();

  abstract M message(String id);

  abstract String idOf(M message);

  abstract ConsumerConfiguration<M, M> configuration(MessageController<M> controller);

  @Override
  void publish(String... ids) {
    for (var id : ids) {
      broker.post(message(id));
    }
  }

  @Override
  ActiveConsumerRunner startConsumer(RecordingHandler handler, RetryPlan plan) {
    var settings =
        configuration(message -> handler.handle(idOf(message)))
            .withPollTimeout(Duration.ofMillis(50));
    if (Objects.nonNull(plan)) {
      settings =
          settings
              .withMaxRetries(plan.maxRetries())
              .withMaxBackoff(plan.maxBackoff())
              .withDeadLetterHandler((message, cause) -> deadLetter(idOf(message), cause));
    }
    return new ActiveConsumerRunner(new InMemoryMessageConsumer<>(settings));
  }
}
