package io.plutex.core.message.subscription;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventTypeMapper;
import io.plutex.core.message.broker.adapter.in.consumer.Delivery;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryMessageProducer;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryProducer;
import io.plutex.core.message.broker.io.messagebroker.InMemoryMessageBroker;
import io.plutex.core.message.subscription.EventSubscription.Kind;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class EventSubscriptionIntegrationTest {
  private DomainEventMapper internalMapper;
  private ExternalDomainEventMapper externalMapper;
  private InMemoryMessageBroker<Envelope> broker;
  private InMemoryMessageProducer<DomainEventData, Envelope> internalProducer;
  private InMemoryMessageProducer<DomainEventData, Envelope> externalProducer;

  @BeforeEach
  public void setUp() {
    var internalTypes = DomainEventTypeMapper.create();
    internalTypes.put("OrderCreated", OrderCreated.class);
    internalTypes.put("OrderPaid", OrderPaid.class);
    internalMapper = new DomainEventMapper(internalTypes);

    var externalTypes = ExternalDomainEventTypeMapper.create();
    externalTypes.put("OrderCreated", PublishedOrderCreated.class);
    externalMapper = new ExternalDomainEventMapper(externalTypes);

    broker = new InMemoryMessageBroker<>();
    var writer = new InMemoryProducer<>(broker);
    internalProducer =
        InMemoryMessageProducer.internal(writer, data -> new Envelope(Kind.INTERNAL, data));
    externalProducer =
        InMemoryMessageProducer.external(writer, data -> new Envelope(Kind.EXTERNAL, data));
  }

  @Test
  public void consumer_receivesOnlyTheEventTypesItSubscribedTo() {
    var created = new OrderCreated(UUID.randomUUID(), "order-1", Instant.now(), Map.of());
    var paid = new OrderPaid(UUID.randomUUID(), "order-1", Instant.now(), Map.of());
    internalProducer.post(internalMapper.toData(created));
    internalProducer.post(internalMapper.toData(paid));

    var received = new ArrayList<DomainEventData>();
    deliverTo(new ConsumerRegistration(internal("notify-payment", OrderPaid.class), received::add));

    assertEquals(List.of(paid), internalMapper.toDomain(received));
  }

  @Test
  public void consumers_withOverlappingSubscriptionsEachReceiveTheirOwnEvents() {
    var created = new OrderCreated(UUID.randomUUID(), "order-1", Instant.now(), Map.of());
    var paid = new OrderPaid(UUID.randomUUID(), "order-1", Instant.now(), Map.of());
    internalProducer.post(internalMapper.toData(created));
    internalProducer.post(internalMapper.toData(paid));

    var invoiceEvents = new ArrayList<DomainEventData>();
    var paymentEvents = new ArrayList<DomainEventData>();
    deliverTo(
        new ConsumerRegistration(
            internal("notify-invoice", OrderCreated.class, OrderPaid.class), invoiceEvents::add),
        new ConsumerRegistration(internal("notify-payment", OrderPaid.class), paymentEvents::add));

    assertEquals(List.of(created, paid), internalMapper.toDomain(invoiceEvents));
    assertEquals(List.of(paid), internalMapper.toDomain(paymentEvents));
  }

  @Test
  public void internalAndExternalSubscriptions_doNotReceiveEachOthersEvents() {
    var created = new OrderCreated(UUID.randomUUID(), "order-1", Instant.now(), Map.of());
    var published =
        new PublishedOrderCreated(UUID.randomUUID(), "order-1", Instant.now(), Map.of());
    internalProducer.post(internalMapper.toData(created));
    externalProducer.post(externalMapper.toData(published));

    var internalEvents = new ArrayList<DomainEventData>();
    var externalEvents = new ArrayList<DomainEventData>();
    var externalSubscription =
        EventSubscriptions.external(
            "audit-order", externalMapper, Set.of(PublishedOrderCreated.class));
    deliverTo(
        new ConsumerRegistration(
            internal("notify-invoice", OrderCreated.class), internalEvents::add),
        new ConsumerRegistration(externalSubscription, externalEvents::add));

    assertEquals(List.of(created), internalMapper.toDomain(internalEvents));
    assertEquals(
        List.of(published), externalEvents.stream().map(externalMapper::toDomain).toList());
  }

  @Test
  public void subscribing_rejectsAnEventClassTheMapperDoesNotKnow() {
    assertThrows(
        IllegalArgumentException.class, () -> internal("notify-invoice", UnregisteredEvent.class));
  }

  @Test
  public void registering_rejectsTwoConsumersWithTheSameName() {
    var first =
        new ConsumerRegistration(internal("notify-invoice", OrderCreated.class), data -> {});
    var second = new ConsumerRegistration(internal("notify-invoice", OrderPaid.class), data -> {});

    var exception =
        assertThrows(
            IllegalArgumentException.class,
            () -> ConsumerRegistration.index(Stream.of(first, second)));
    assertTrue(exception.getMessage().contains("notify-invoice"));
  }

  @SafeVarargs
  private EventSubscription internal(
      String consumer, Class<? extends InternalDomainEvent>... eventClasses) {
    return EventSubscriptions.internal(consumer, internalMapper, Set.of(eventClasses));
  }

  private void deliverTo(ConsumerRegistration... registrations) {
    for (var registration : ConsumerRegistration.index(Stream.of(registrations)).values()) {
      var configuration =
          ConsumerConfiguration.ofDelivery(
                  new InMemoryConsumer<>(broker),
                  envelope -> envelope.matches(registration.subscription()),
                  Envelope::data,
                  Delivery.direct(registration.messageController()))
              .withMaxRetries(0);
      try (var consumer = new InMemoryMessageConsumer<>(configuration)) {
        assertTrue(consumer.pollUntil(broker.size()));
      }
    }
  }

  record Envelope(Kind kind, DomainEventData data) {
    boolean matches(EventSubscription subscription) {
      return kind == subscription.kind() && subscription.eventTypes().contains(data.eventType());
    }
  }

  record OrderCreated(UUID id, String orderId, Instant occurredOn, Map<String, String> metadata)
      implements InternalDomainEvent {
    @Override
    public String source() {
      return orderId;
    }
  }

  record OrderPaid(UUID id, String orderId, Instant occurredOn, Map<String, String> metadata)
      implements InternalDomainEvent {
    @Override
    public String source() {
      return orderId;
    }
  }

  record UnregisteredEvent(
      UUID id, String orderId, Instant occurredOn, Map<String, String> metadata)
      implements InternalDomainEvent {
    @Override
    public String source() {
      return orderId;
    }
  }

  record PublishedOrderCreated(
      UUID id, String orderId, Instant occurredOn, Map<String, String> metadata)
      implements ExternalDomainEvent {
    @Override
    public String source() {
      return orderId;
    }
  }
}
