package io.plutex.audit.log.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.audit.common.adapter.in.messaging.AuditMessagingQueues;
import io.plutex.audit.log.entity.query.AuditLog;
import io.plutex.audit.log.entity.query.FieldChange;
import io.plutex.audit.log.entity.query.Table;
import io.plutex.audit.log.usecase.port.in.WhenRecordChangedAppendAuditLogMaterializer;
import io.plutex.audit.testing.AuditUseCaseTest;
import io.plutex.audit.testing.WithAuditLog;
import io.plutex.core.dbc.PreconditionViolationException;
import io.plutex.core.ddd.cqrs.usecase.query.Archive;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventDataBuilder;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.core.ddd.usecase.port.inout.messaging.ExternalDomainEventPublisher;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.Action;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.RecordChanged;
import io.plutex.integration.message.testing.api.broker.TestMessageBroker;
import io.plutex.integration.message.testing.api.inbox.InboxAssertions;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@AuditUseCaseTest
@WithAuditLog
class AppendAuditLogWhenRecordChangedServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");
  private static final String PENDING = "{\"status\":\"PENDING\"}";
  private static final String PAID = "{\"status\":\"PAID\"}";

  @Autowired
  private WhenRecordChangedAppendAuditLogMaterializer materializeAuditLog;

  @Autowired
  private ExternalDomainEventMapper externalEventMapper;

  @Autowired
  private Archive<AuditLog, Long> auditLogs;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private ExternalDomainEventPublisher<ExternalDomainEvent> publisher;

  @Autowired
  private TestMessageBroker broker;

  @Autowired
  private InboxAssertions inbox;

  @Test
  void execute_recordsAnInsertWithOnlyTheInitialSnapshot() {
    var input = inputFor(orderInserted());

    var output = materializeAuditLog.execute(input);

    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isNotBlank();
    var log = auditLogs.findById(Long.valueOf(output.getId())).orElseThrow();
    assertThat(log.getTable()).isEqualTo(new Table("order-1", "orders"));
    assertThat(log.getAction()).isEqualTo("INSERT");
    assertThat(log.getFieldChange()).isEqualTo(new FieldChange(null, PENDING));
    assertThat(log.getChangedBy()).isEqualTo("system");
    assertThat(log.getCreatedAt()).isEqualTo(CREATED_AT);
  }

  @Test
  void execute_appendsAnUpdateWithoutOverwritingTheOriginalAuditLog() {
    // Given an order whose initial snapshot is already in the audit log
    var original = materializeAuditLog.execute(inputFor(orderInserted()));
    assertThat(original.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    Instant paidAt = CREATED_AT.plusSeconds(60);
    var payment =
        new RecordChanged(
            UUID.randomUUID(), "orders", "order-1", Action.UPDATE, PENDING, PAID, "alice", paidAt);

    // When the payment is recorded
    var output = materializeAuditLog.execute(inputFor(payment));

    // Then both versions of the same order can be retrieved by their audit log IDs
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getId()).isNotEqualTo(original.getId());
    assertThat(auditLogCount()).isEqualTo(2);
    var update = auditLogs.findById(Long.valueOf(output.getId())).orElseThrow();
    assertThat(update.getTable()).isEqualTo(new Table("order-1", "orders"));
    assertThat(update.getAction()).isEqualTo("UPDATE");
    assertThat(update.getFieldChange()).isEqualTo(new FieldChange(PENDING, PAID));
    assertThat(update.getChangedBy()).isEqualTo("alice");
    assertThat(update.getCreatedAt()).isEqualTo(paidAt);
    var insert = auditLogs.findById(Long.valueOf(original.getId())).orElseThrow();
    assertThat(insert.getFieldChange()).isEqualTo(new FieldChange(null, PENDING));
  }

  @Test
  void execute_ignoresUnrelatedEventsWithoutWritingAnAuditLog() {
    var other =
        DomainEventDataBuilder.json("external.order.Created", Map.of("id", "order-1")).build();

    var output = materializeAuditLog.execute(DomainEventDataInput.create().setEvent(other));

    assertThat(output.getExitCode()).isEqualTo(ExitCode.IGNORED);
    assertThat(output.getId()).isNull();
    assertThat(auditLogCount()).isZero();
  }

  @Test
  void execute_preservesTheCauseWhenARecordChangedPayloadCannotBeRead() {
    String type = externalEventMapper.typeOf(RecordChanged.class);
    var invalid = DomainEventDataBuilder.json(type, Map.of("id", "invalid-uuid")).build();
    var input = DomainEventDataInput.create().setEvent(invalid);

    assertThatThrownBy(() -> materializeAuditLog.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);
    assertThat(auditLogCount()).isZero();
  }

  @Test
  void execute_preservesTheStorageFailureWithoutLeavingAnAuditLog() {
    // The event can be decoded, but audit_log.changed_by is VARCHAR(255).
    var event =
        new RecordChanged(
            UUID.randomUUID(),
            "orders",
            "order-1",
            Action.INSERT,
            null,
            PENDING,
            "a".repeat(256),
            CREATED_AT);
    var input = inputFor(event);

    assertThatThrownBy(() -> materializeAuditLog.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(DataIntegrityViolationException.class);
    assertThat(auditLogCount()).isZero();
  }

  @Test
  void execute_requiresAnInput() {
    assertThatThrownBy(() -> materializeAuditLog.execute(null))
        .isInstanceOf(PreconditionViolationException.class)
        .hasMessageContaining("[input]");
    assertThat(auditLogCount()).isZero();
  }

  @Test
  void execute_requiresAnEvent() {
    var input = DomainEventDataInput.create();

    assertThatThrownBy(() -> materializeAuditLog.execute(input))
        .isInstanceOf(PreconditionViolationException.class)
        .hasMessageContaining("[event]");
    assertThat(auditLogCount()).isZero();
  }

  @Test
  void delivery_keepsOneAuditLogWhenTheSameEventIsDeliveredAgain() {
    // Given the audit consumer has processed the insert
    var event = orderInserted();
    publisher.publish(event);
    broker.drain();
    inbox.assertProcessed(event.id(), AuditMessagingQueues.ExternalDomainEvent.LOG_APPEND);
    assertThat(auditLogCount()).isOne();

    // When the broker delivers the same event ID again
    publisher.publish(event);
    broker.drain();

    // Then the inbox prevents a second entry for that change
    inbox.assertProcessed(event.id(), AuditMessagingQueues.ExternalDomainEvent.LOG_APPEND);
    assertThat(auditLogCount()).isOne();
  }

  private RecordChanged orderInserted() {
    return new RecordChanged(
        UUID.randomUUID(), "orders", "order-1", Action.INSERT, null, PENDING, "system", CREATED_AT);
  }

  private DomainEventDataInput inputFor(RecordChanged event) {
    return DomainEventDataInput.create().setEvent(externalEventMapper.toData(event));
  }

  private int auditLogCount() {
    return JdbcTestUtils.countRowsInTable(jdbc, "audit_log");
  }
}
