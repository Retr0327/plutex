package io.plutex.integration.message.internal.inbox.internal;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.message.broker.adapter.in.consumer.Delivery;
import io.plutex.core.message.controller.adapter.in.MessageController;
import io.plutex.core.message.controller.adapter.in.MessageControllerException;
import io.plutex.core.message.subscription.ConsumerRegistration;
import io.plutex.integration.common.api.env.MessagingEnv;
import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxEntity;
import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxStatus;
import io.plutex.integration.message.internal.inbox.internal.persistence.jpa.InboxJpaRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

final class InboxMessageController implements MessageController<Delivery<DomainEventData>> {
  private final String consumer;
  private final MessageController<DomainEventData> handler;
  private final MessagingEnv.Inbox env;
  private final InboxJpaRepository inboxJpaRepository;
  private final TransactionTemplate transactionTemplate;
  private final Consumer<RuntimeException> onFailure;

  InboxMessageController(
      ConsumerRegistration registration,
      MessagingEnv.Inbox env,
      InboxJpaRepository inboxJpaRepository,
      TransactionTemplate transactionTemplate,
      Consumer<RuntimeException> onFailure) {
    this.consumer = registration.subscription().consumer();
    this.handler = registration.messageController();
    this.env = Objects.requireNonNull(env);
    this.inboxJpaRepository = Objects.requireNonNull(inboxJpaRepository);
    this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    this.onFailure = Objects.requireNonNull(onFailure);
  }

  @Override
  public void execute(Delivery<DomainEventData> delivery) {
    DomainEventData data = delivery.message();
    try {
      register(data);
    } catch (RuntimeException failure) {
      onFailure.accept(failure);
      throw new MessageControllerException(failure);
    }

    // The committed inbox row owns retries from this point on.
    delivery.acknowledge();

    try {
      // Business writes and PROCESSED must commit together.
      transactionTemplate.executeWithoutResult(tx -> process(data));
    } catch (RuntimeException failure) {
      handleFailure(data.id().toString(), failure);
    }
  }

  private void register(DomainEventData data) {
    String eventId = data.id().toString();
    long now = Instant.now().getEpochSecond();
    InboxEntity entity =
        new InboxEntity()
            .setConsumer(consumer)
            .setEventId(eventId)
            .setEventType(data.eventType())
            .setStatus(InboxStatus.PENDING)
            .setPayload(new String(data.payload(), StandardCharsets.UTF_8))
            .setMetadata(new String(data.metadata(), StandardCharsets.UTF_8))
            .setAttemptCount(0)
            // The relayer can recover a PENDING row if the handler never runs.
            .setNextRetryAt(now + env.getRedeliveryDelay().toSeconds())
            .setCreatedAt(now);

    try {
      transactionTemplate.executeWithoutResult(tx -> inboxJpaRepository.saveAndFlush(entity));
    } catch (DataIntegrityViolationException insertError) {
      // A redelivery can reuse the committed row. Its status is checked under lock.
      if (!inboxJpaRepository.existsByEventIdAndConsumer(eventId, consumer)) {
        throw insertError;
      }
    }
  }

  private void process(DomainEventData data) {
    Optional<InboxEntity> locked =
        inboxJpaRepository.findForUpdateByEventIdAndConsumer(data.id().toString(), consumer);
    if (locked.isEmpty()) {
      return;
    }

    InboxEntity inbox = locked.get();
    boolean ready =
        inbox.getStatus() == InboxStatus.PENDING
            || (inbox.getStatus() == InboxStatus.RETRY_WAIT
                && inbox.getNextRetryAt() <= Instant.now().getEpochSecond());
    if (!ready) {
      return;
    }

    handler.execute(
        new DomainEventData(
            UUID.fromString(inbox.getEventId()),
            inbox.getEventType(),
            data.contentType(),
            inbox.getPayload().getBytes(StandardCharsets.UTF_8),
            inbox.getMetadata().getBytes(StandardCharsets.UTF_8)));

    // A handler can clear the persistence context while updating its aggregate.
    inboxJpaRepository.save(
        inbox.setStatus(InboxStatus.PROCESSED).setCompletedAt(Instant.now().getEpochSecond()));
  }

  private void handleFailure(String eventId, RuntimeException failure) {
    try {
      // Reacquire the lock in a new transaction after the handler rolled back.
      transactionTemplate.executeWithoutResult(tx -> markFailed(eventId, failure.toString()));
    } catch (RuntimeException recordingFailure) {
      if (recordingFailure != failure) {
        failure.addSuppressed(recordingFailure);
      }
    }
    onFailure.accept(failure);
  }

  private void markFailed(String eventId, String error) {
    Optional<InboxEntity> locked =
        inboxJpaRepository.findForUpdateByEventIdAndConsumer(eventId, consumer);
    if (locked.isEmpty() || !isOpen(locked.get())) {
      return;
    }

    InboxEntity inbox = locked.get();
    long now = Instant.now().getEpochSecond();
    if (error.length() > env.getMaxErrorLength()) {
      error = error.substring(0, env.getMaxErrorLength());
    }

    int attempts = inbox.getAttemptCount() + 1;
    inbox.setAttemptCount(attempts).setError(error);
    if (attempts >= env.getMaxAttempts()) {
      inbox.setStatus(InboxStatus.QUARANTINED).setQuarantinedAt(now);
    } else {
      long delay =
          Math.min(
              env.getBaseBackoff().toSeconds() << Math.min(attempts - 1, 16),
              env.getMaxBackoff().toSeconds());
      inbox.setStatus(InboxStatus.RETRY_WAIT).setNextRetryAt(now + delay);
    }
  }

  private static boolean isOpen(InboxEntity inbox) {
    return inbox.getStatus() == InboxStatus.PENDING || inbox.getStatus() == InboxStatus.RETRY_WAIT;
  }
}
