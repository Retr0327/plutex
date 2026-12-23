package io.plutex.integration.message.internal.outbox.internal.service;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.ddd.usecase.port.inout.messaging.PostEventFailureException;
import io.plutex.integration.message.api.outbox.OutboxErrorCode;
import io.plutex.integration.message.api.outbox.RelayOutbox;
import io.plutex.integration.message.internal.outbox.internal.persistence.entity.OutboxEntity;
import io.plutex.integration.message.internal.outbox.internal.persistence.jpa.repository.OutboxJpaRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.TransactionException;

public final class RelayOutboxService implements RelayOutbox {
  private final OutboxJpaRepository outboxJpaRepository;
  private final DomainEventDataPublisher domainEventDataPublisher;
  private final ExecutorService executor;

  public RelayOutboxService(
      OutboxJpaRepository outboxJpaRepository,
      DomainEventDataPublisher domainEventDataPublisher,
      ExecutorService executor) {
    this.outboxJpaRepository = Objects.requireNonNull(outboxJpaRepository);
    this.domainEventDataPublisher = Objects.requireNonNull(domainEventDataPublisher);
    this.executor = Objects.requireNonNull(executor);
  }

  private record RelayResult(List<Long> confirmedIds, int failedCount, String error) {}

  @Override
  public RelayOutboxOutput execute(RelayOutboxInput input) {
    AtomicBoolean interrupted = new AtomicBoolean();
    RelayResult result = new RelayResult(List.of(), 0, null);

    try {
      List<OutboxEntity> outboxList =
          outboxJpaRepository.findByPublishedAtIsNullOrderByIdAsc(
              PageRequest.of(0, input.getBatchSize()));
      if (outboxList.isEmpty()) {
        return RelayOutboxOutput.succeed();
      }

      result = relayGroups(outboxList, interrupted);
      if (!result.confirmedIds().isEmpty()) {
        outboxJpaRepository.markPublishedBatch(
            result.confirmedIds(), Instant.now().getEpochSecond());
      }

      int success = result.confirmedIds().size();
      int failed = result.failedCount();
      String error = interrupted.get() ? "Outbox relay interrupted" : result.error();
      return Objects.isNull(error)
          ? RelayOutboxOutput.succeed(success, failed)
          : RelayOutboxOutput.fail(success, failed, OutboxErrorCode.SERVER_ERROR, error);
    } catch (DataAccessException | TransactionException e) {
      return RelayOutboxOutput.fail(
          result.confirmedIds().size(),
          result.failedCount(),
          OutboxErrorCode.SERVER_ERROR,
          e.getMessage());
    } finally {
      if (interrupted.get()) {
        Thread.currentThread().interrupt();
      }
    }
  }

  private RelayResult relayGroups(List<OutboxEntity> outboxList, AtomicBoolean interrupted) {
    var groups = new LinkedHashMap<String, List<OutboxEntity>>();
    for (OutboxEntity outbox : outboxList) {
      groups.computeIfAbsent(outbox.getAggregateId(), key -> new ArrayList<>()).add(outbox);
    }

    var tasks = new ArrayList<Future<RelayResult>>(groups.size());
    String error = null;
    for (List<OutboxEntity> group : groups.values()) {
      if (Thread.interrupted()) {
        interrupted.set(true);
        break;
      }
      try {
        tasks.add(executor.submit(() -> relayGroup(group, interrupted)));
      } catch (RejectedExecutionException e) {
        error = e.toString();
        break;
      }
    }

    ArrayList<Long> confirmed = new ArrayList<Long>(outboxList.size());
    int failed = 0;
    for (var task : tasks) {
      var result = awaitGroup(task, interrupted);
      confirmed.addAll(result.confirmedIds());
      failed += result.failedCount();
      if (Objects.isNull(error)) {
        error = result.error();
      }
    }
    return new RelayResult(confirmed, failed, error);
  }

  private RelayResult awaitGroup(Future<RelayResult> task, AtomicBoolean interrupted) {
    while (true) {
      try {
        return task.get();
      } catch (InterruptedException e) {
        interrupted.set(true);
      } catch (ExecutionException | CancellationException e) {
        return new RelayResult(List.of(), 0, e.toString());
      }
    }
  }

  private RelayResult relayGroup(List<OutboxEntity> outboxList, AtomicBoolean interrupted) {
    ArrayList<Long> ids = new ArrayList<Long>(outboxList.size());
    for (OutboxEntity outbox : outboxList) {
      if (interrupted.get() || Thread.currentThread().isInterrupted()) {
        return new RelayResult(ids, 0, "Outbox group interrupted");
      }
      try {
        domainEventDataPublisher.publishInternal(
            new DomainEventData(
                UUID.fromString(outbox.getEventId()),
                outbox.getEventType(),
                "application/json",
                outbox.getPayload().getBytes(StandardCharsets.UTF_8),
                outbox.getMetadata().getBytes(StandardCharsets.UTF_8)));

        ids.add(outbox.getId());
      } catch (PostEventFailureException e) {
        String error = Thread.currentThread().isInterrupted() ? e.toString() : null;
        return new RelayResult(ids, 1, error);
      } catch (RuntimeException e) {
        return new RelayResult(ids, 0, e.toString());
      }
    }
    return new RelayResult(ids, 0, null);
  }
}
