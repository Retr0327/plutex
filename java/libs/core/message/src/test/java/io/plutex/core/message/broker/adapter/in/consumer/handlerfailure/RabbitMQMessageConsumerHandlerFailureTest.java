package io.plutex.core.message.broker.adapter.in.consumer.handlerfailure;

import io.plutex.core.message.broker.adapter.in.consumer.RabbitMQMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.support.RabbitMQDriver;
import io.plutex.core.message.broker.adapter.in.consumer.support.RecordingHandler;
import java.io.IOException;
import java.util.Objects;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.RegisterExtension;

@Tag("integration")
class RabbitMQMessageConsumerHandlerFailureTest extends HandlerFailureTemplate {
  @RegisterExtension
  final RabbitMQDriver broker = new RabbitMQDriver();

  @Override
  void publish(String... ids) throws IOException {
    broker.publish(ids);
  }

  @Override
  RabbitMQMessageConsumer<String> startConsumer(RecordingHandler handler, RetryPlan plan)
      throws IOException {
    var settings = broker.configuration(String.class, handler::handle);
    if (Objects.nonNull(plan)) {
      settings =
          settings
              .withMaxRetries(plan.maxRetries())
              .withMaxBackoff(plan.maxBackoff())
              .withDeadLetterHandler(this::deadLetter);
    }
    return broker.subscribe(settings);
  }
}
