package io.plutex.integration.message.internal.inbox.internal.service;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.inout.messaging.DomainEventDataPublisher;
import io.plutex.core.ddd.usecase.port.inout.messaging.PostEventFailureException;
import io.plutex.integration.common.api.env.MessagingEnv;
import io.plutex.integration.message.api.inbox.InboxErrorCode;
import io.plutex.integration.message.api.inbox.RelayInbox;
import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxEntity;
import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxStatus;
import io.plutex.integration.message.internal.inbox.internal.persistence.jpa.InboxJpaRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.TransactionException;

public final class RelayInboxService implements RelayInbox {
  private static final Set<InboxStatus> RELAYABLE_STATUSES =
      Set.of(InboxStatus.PENDING, InboxStatus.RETRY_WAIT);

  private final InboxJpaRepository repository;
  private final DomainEventDataPublisher domainEventDataPublisher;
  private final long redeliveryDelaySeconds;

  public RelayInboxService(
      InboxJpaRepository repository,
      DomainEventDataPublisher domainEventDataPublisher,
      MessagingEnv.Inbox env) {
    this.repository = repository;
    this.domainEventDataPublisher = domainEventDataPublisher;
    this.redeliveryDelaySeconds = env.getRedeliveryDelay().toSeconds();
  }

  @Override
  public RelayInboxOutput execute(RelayInboxInput input) {
    int successCount = 0;
    int failedCount = 0;
    String firstFailure = "";

    try {
      long cutoff = Instant.now().getEpochSecond();
      var rows =
          repository.findDue(RELAYABLE_STATUSES, cutoff, PageRequest.of(0, input.getBatchSize()));

      for (var row : rows) {
        if (Thread.currentThread().isInterrupted()) {
          break;
        }

        // PENDING lets the listener run immediately. The new deadline lets the relay
        // recover
        // if publishing fails or the worker stops after committing this update.
        long redeliverAt = Instant.now().getEpochSecond() + redeliveryDelaySeconds;
        int updated =
            repository.prepareRedelivery(
                row.getId(), InboxStatus.PENDING, RELAYABLE_STATUSES, cutoff, redeliverAt);
        if (updated == 0) {
          // The listener already completed or rescheduled this entry.
          continue;
        }

        try {
          domainEventDataPublisher.redeliverTo(row.getConsumer(), toDomainEventData(row));
          successCount++;
        } catch (PostEventFailureException e) {
          if (failedCount == 0) {
            firstFailure = e.getMessage();
          }
          failedCount++;
        }
      }

      if (Thread.currentThread().isInterrupted()) {
        return RelayInboxOutput.fail(
            successCount, failedCount, InboxErrorCode.SERVER_ERROR, "Inbox relay interrupted");
      }
      return RelayInboxOutput.succeed(successCount, failedCount).setMessage(firstFailure);
    } catch (DataAccessException | TransactionException e) {
      return RelayInboxOutput.fail(
          successCount, failedCount, InboxErrorCode.SERVER_ERROR, e.getMessage());
    }
  }

  private DomainEventData toDomainEventData(InboxEntity row) {
    return new DomainEventData(
        UUID.fromString(row.getEventId()),
        row.getEventType(),
        "application/json",
        row.getPayload().getBytes(StandardCharsets.UTF_8),
        row.getMetadata().getBytes(StandardCharsets.UTF_8));
  }
}
