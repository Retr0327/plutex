package io.plutex.integration.message.testing.internal.broker;

import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.ddd.usecase.port.inout.messaging.PostEventFailureException;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryMessageProducer;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryProducer;
import io.plutex.core.message.broker.adapter.out.publisher.GenericDomainEventDataPublisher;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import io.plutex.integration.message.internal.inbox.api.InboxMessageControllerFactory;
import io.plutex.integration.message.testing.api.broker.TestMessageBroker;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.event.BeforeTestMethodEvent;

@Configuration(proxyBeanMethods = false)
public class BrokerTestConfig {
  private static final int MAX_DRAIN_ROUNDS = 100;

  @Bean
  InMemoryEventCollector testEventCollector() {
    return new InMemoryEventCollector();
  }

  @Bean
  InMemoryMessageBroker<Message> messageLog() {
    return new InMemoryMessageBroker<>();
  }

  @Bean
  DomainEventDataPublisher domainEventDataPublisher(
      InMemoryMessageBroker<Message> log, ObjectProvider<ConsumerRegistration> registrations) {
    var routes = ConsumerRegistration.index(registrations.stream());
    var writer = new InMemoryProducer<>(log);
    var internal =
        InMemoryMessageProducer.internal(writer, data -> new Message(Kind.INTERNAL, data, null));
    return new GenericDomainEventDataPublisher(
        internal,
        (queue, data) -> {
          var route = routes.get(queue);
          if (Objects.isNull(route)) {
            throw new PostEventFailureException("Unknown inbox queue " + queue);
          }
          writer.send(new Message(route.subscription().kind(), data, queue));
        });
  }

  @Bean
  TestMessageBroker testMessageBroker(
      InMemoryMessageBroker<Message> log,
      ObjectProvider<ConsumerRegistration> registrations,
      InboxMessageControllerFactory inboxControllerFactory,
      InMemoryEventCollector collector) {
    var consumers =
        ConsumerRegistration.index(registrations.stream()).values().stream()
            .map(
                registration -> {
                  var controller =
                      inboxControllerFactory.create(
                          registration,
                          failure -> {
                            throw new AssertionError(
                                "Inbox delivery failed for "
                                    + registration.subscription().consumer(),
                                failure);
                          });
                  var configuration =
                      InMemoryMessageConsumer.ConsumerConfiguration.ofDelivery(
                              new InMemoryConsumer<>(log),
                              message -> message.matches(registration.subscription()),
                              Message::copyData,
                              controller)
                          .withMaxRetries(0);
                  return new InMemoryMessageConsumer<>(configuration);
                })
            .toList();

    return new TestMessageBroker() {
      private int observed;

      @Override
      public int size() {
        return log.size();
      }

      @Override
      public void drain() {
        // All consumers stop at the same log position so events published by handlers
        // wait until the next round, regardless of consumer order.
        // A cycle like A -> B -> A can generate fresh IDs that bypass inbox deduplication.
        // Capping rounds prevents the test from hanging while allowing large batches.
        for (int round = 0; round < MAX_DRAIN_ROUNDS; round++) {
          int end = log.size();
          for (var message : log.poll(observed, end - observed)) {
            collector.record(message);
            observed++;
          }
          for (var consumer : consumers) {
            if (!consumer.pollUntil(end)) {
              throw new AssertionError("Delivery was not acknowledged");
            }
          }
          if (log.size() <= end) {
            return;
          }
        }
        var pending = log.poll(observed, 1).getFirst().data();
        throw new AssertionError(
            "Possible circular event publication after %d rounds. Pending event %s (%s)"
                .formatted(MAX_DRAIN_ROUNDS, pending.eventType(), pending.id()));
      }

      @Override
      public void reset() {
        log.clear();
        observed = 0;
        collector.clear();
        consumers.forEach(InMemoryMessageConsumer::reset);
      }
    };
  }

  @Bean
  ApplicationListener<BeforeTestMethodEvent> resetBroker(TestMessageBroker broker) {
    return event -> broker.reset();
  }
}
