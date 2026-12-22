package io.plutex.core.message.broker.io.messagebroker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.plutex.core.ddd.model.DomainEventTypeMapper;
import io.plutex.core.ddd.model.InternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer;
import io.plutex.core.message.broker.adapter.in.consumer.InMemoryMessageConsumer.ConsumerConfiguration;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryMessageProducer;
import io.plutex.core.message.broker.adapter.out.producer.InMemoryProducer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class InMemoryMessageBrokerTest {
  private final InMemoryMessageBroker<String> broker = new InMemoryMessageBroker<>();

  private DomainEventMapper eventMapper;
  private InMemoryMessageBroker<DomainEventData> eventBroker;
  private InMemoryMessageProducer<DomainEventData, DomainEventData> producer;

  @BeforeEach
  public void setUp() {
    var typeMapper = DomainEventTypeMapper.create();
    typeMapper.put("OrderCreated", OrderCreated.class);
    typeMapper.put("OrderPaid", OrderPaid.class);
    eventMapper = new DomainEventMapper(typeMapper);
    eventBroker = new InMemoryMessageBroker<>();
    producer = InMemoryMessageProducer.internal(new InMemoryProducer<>(eventBroker));
  }

  @Test
  public void newBroker_isEmpty() {
    assertEquals(0, broker.size());
    assertEquals(List.of(), broker.poll(0, 10));
  }

  @Test
  public void post_storesMessagesInOrder() {
    postAll("a", "b", "c");
    assertEquals(3, broker.size());
    assertEquals(List.of("a", "b", "c"), broker.poll(0, 3));
  }

  @Test
  public void post_keepsDuplicateMessages() {
    postAll("a", "a");
    assertEquals(List.of("a", "a"), broker.poll(0, 2));
  }

  @Test
  public void post_rejectsNullWithoutStoringIt() {
    assertThrows(NullPointerException.class, () -> broker.post(null));
    assertEquals(0, broker.size());
  }

  @Test
  public void poll_readsFromTheGivenIndexUpToTheLimit() {
    postAll("a", "b", "c");
    assertEquals(List.of("a", "b"), broker.poll(0, 2));
    assertEquals(List.of("b", "c"), broker.poll(1, 2));
    assertEquals(List.of("b"), broker.poll(1, 1));
  }

  @Test
  public void poll_returnsOnlyTheRemainingMessagesWhenTheLimitExceedsThem() {
    postAll("a", "b", "c");
    assertEquals(List.of("c"), broker.poll(2, 2));
    assertEquals(List.of("b", "c"), broker.poll(1, Integer.MAX_VALUE));
  }

  @Test
  public void poll_returnsEmptyAtOrBeyondTheEnd() {
    postAll("a", "b");
    assertEquals(List.of(), broker.poll(2, 2));
    assertEquals(List.of(), broker.poll(10, 2));
    assertEquals(List.of(), broker.poll(Integer.MAX_VALUE, Integer.MAX_VALUE));
  }

  @Test
  public void poll_returnsEmptyForAZeroLimit() {
    postAll("a");
    assertEquals(List.of(), broker.poll(0, 0));
  }

  @Test
  public void poll_rejectsANegativeIndexOrLimit() {
    postAll("a", "b");
    assertThrows(IllegalArgumentException.class, () -> broker.poll(-1, 2));
    assertThrows(IllegalArgumentException.class, () -> broker.poll(0, -1));
  }

  @Test
  public void poll_doesNotRemoveMessages() {
    postAll("a", "b");
    assertEquals(broker.poll(0, 2), broker.poll(0, 2));
    assertEquals(2, broker.size());
  }

  @Test
  public void poll_returnsAnImmutableSnapshot() {
    postAll("a", "b");
    var single = broker.poll(0, 1);
    var multiple = broker.poll(0, 2);

    broker.post("c");
    broker.clear();

    assertEquals(List.of("a"), single);
    assertEquals(List.of("a", "b"), multiple);
    assertThrows(UnsupportedOperationException.class, () -> single.add("x"));
    assertThrows(UnsupportedOperationException.class, () -> multiple.add("x"));
  }

  @Test
  public void clear_removesAllMessagesAndRestartsTheIndex() {
    postAll("a", "b");
    broker.clear();
    assertEquals(0, broker.size());
    assertEquals(List.of(), broker.poll(0, 2));

    broker.post("c");
    assertEquals(List.of("c"), broker.poll(0, 1));
  }

  @Test
  public void post_losesNoMessagesUnderConcurrentProducers() throws Exception {
    int producers = 8;
    int messagesPerProducer = 1_000;
    int total = producers * messagesPerProducer;
    var concurrentBroker = new InMemoryMessageBroker<Integer>();
    var start = new CountDownLatch(1);

    try (var executor = Executors.newFixedThreadPool(producers)) {
      var futures = new ArrayList<Future<Void>>();
      for (int i = 0; i < producers; i++) {
        int first = i * messagesPerProducer;
        Callable<Void> task =
            () -> {
              start.await();
              for (int message = first; message < first + messagesPerProducer; message++) {
                concurrentBroker.post(message);
              }
              return null;
            };
        futures.add(executor.submit(task));
      }
      start.countDown();
      for (var future : futures) {
        future.get();
      }
    }

    assertEquals(total, concurrentBroker.size());
    assertEquals(total, new HashSet<>(concurrentBroker.poll(0, total)).size());
  }

  @Test
  public void producer_postsMappedDomainEventsToTheBroker() {
    var orderCreated = orderCreated("order-1");
    var data = eventMapper.toData(orderCreated);

    producer.post(data);

    assertEquals(1, eventBroker.size());
    assertEquals(List.of(data), eventBroker.poll(0, 1));
    assertEquals(orderCreated, eventMapper.toDomain(eventBroker.poll(0, 1).getFirst()));
  }

  @Test
  public void consumers_independentlyReceiveTheDomainEventsPostedByTheProducer() {
    var orderCreated = orderCreated("order-1");
    var orderPaid = orderPaid("order-1");
    producer.post(eventMapper.toData(orderCreated));
    producer.post(eventMapper.toData(orderPaid));

    var received1 = new ArrayList<DomainEventData>();
    var received2 = new ArrayList<DomainEventData>();
    try (var consumer1 = consumer(received1);
        var consumer2 = consumer(received2)) {
      assertTrue(consumer1.pollUntil(2));
      assertTrue(consumer2.pollUntil(1));

      assertEquals(List.of(orderCreated, orderPaid), eventMapper.toDomain(received1));
      assertEquals(List.of(orderCreated), eventMapper.toDomain(received2));
      assertEquals(2, consumer1.getCurrentIndex());
      assertEquals(1, consumer2.getCurrentIndex());

      assertTrue(consumer2.pollUntil(2));
      assertEquals(List.of(orderCreated, orderPaid), eventMapper.toDomain(received2));
      assertEquals(2, consumer2.getCurrentIndex());
    }
    assertEquals(2, eventBroker.size());
  }

  private void postAll(String... messages) {
    for (var message : messages) {
      broker.post(message);
    }
  }

  private InMemoryMessageConsumer<DomainEventData, DomainEventData> consumer(
      List<DomainEventData> received) {
    return new InMemoryMessageConsumer<>(
        ConsumerConfiguration.of(
            new InMemoryConsumer<>(eventBroker), received::add, DomainEventData.class));
  }

  private static OrderCreated orderCreated(String orderId) {
    return new OrderCreated(UUID.randomUUID(), orderId, Instant.now(), Map.of());
  }

  private static OrderPaid orderPaid(String orderId) {
    return new OrderPaid(UUID.randomUUID(), orderId, Instant.now(), Map.of());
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
}
