package io.plutex.audit.log.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.audit.log.usecase.port.AuditLogDto;
import io.plutex.audit.log.usecase.port.in.AuditLogUseCaseErrorCode;
import io.plutex.audit.log.usecase.port.in.GetAuditLogListUseCase;
import io.plutex.audit.log.usecase.port.in.GetAuditLogListUseCase.GetAuditLogListInput;
import io.plutex.audit.log.usecase.port.in.WhenRecordChangedAppendAuditLogMaterializer;
import io.plutex.audit.testing.AuditUseCaseTest;
import io.plutex.audit.testing.WithAuditLog;
import io.plutex.core.dbc.PreconditionViolationException;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.ExitCode;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventMapper;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.Action;
import io.plutex.integration.common.api.externalevent.domain.audit.ExternalAuditLogEvents.RecordChanged;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

@AuditUseCaseTest
@WithAuditLog
class GetAuditLogListServiceTest {
  private static final Instant CREATED_AT = Instant.parse("2026-01-15T08:00:00.123Z");

  @Autowired
  private GetAuditLogListUseCase getAuditLogList;

  @Autowired
  private WhenRecordChangedAppendAuditLogMaterializer materializeAuditLog;

  @Autowired
  private ExternalDomainEventMapper externalEventMapper;

  @Test
  void execute_returnsAnEmptyListWhenThereAreNoAuditLogs() {
    var input = new GetAuditLogListInput().setPage(0).setSize(10);

    var output = getAuditLogList.execute(input);

    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getDto()).isEmpty();
    assertThat(output.getTotal()).isZero();
  }

  @Test
  void execute_returnsTheActorAndBothSnapshotsForAnOrderUpdate() {
    String before = "{\"status\":\"PENDING\"}";
    String after = "{\"status\":\"PAID\"}";
    var payment =
        new RecordChanged(
            UUID.randomUUID(),
            "orders",
            "order-1",
            Action.UPDATE,
            before,
            after,
            "alice",
            CREATED_AT);
    long logId = givenAuditLog(payment);

    var output = getAuditLogList.execute(new GetAuditLogListInput().setPage(0).setSize(1));

    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getTotal()).isOne();
    assertThat(output.getDto())
        .containsExactly(
            new AuditLogDto(
                logId,
                "order-1",
                "orders",
                "UPDATE",
                before,
                after,
                "alice",
                CREATED_AT.toEpochMilli()));
  }

  @Test
  void execute_listsNewestChangesFirstAndBreaksTiesByDescendingIdAcrossPages() {
    // Given the newest change arrived first and two earlier changes share a timestamp
    long newest = givenOrderInserted("order-3", CREATED_AT.plusMillis(1));
    long firstAtSameTime = givenOrderInserted("order-1", CREATED_AT);
    long lastAtSameTime = givenOrderInserted("order-2", CREATED_AT);

    // When the page boundary falls between the two simultaneous changes
    var first = getAuditLogList.execute(new GetAuditLogListInput().setPage(0).setSize(2));
    var second = getAuditLogList.execute(new GetAuditLogListInput().setPage(1).setSize(2));

    // Then each change appears once and both pages report the total number of changes
    assertThat(first.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(first.getDto()).extracting(AuditLogDto::id).containsExactly(newest, lastAtSameTime);
    assertThat(first.getTotal()).isEqualTo(3);
    assertThat(second.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(second.getDto()).extracting(AuditLogDto::id).containsExactly(firstAtSameTime);
    assertThat(second.getTotal()).isEqualTo(3);
  }

  @Test
  void execute_acceptsTheLargestValidOffsetAndKeepsTheTotalOnAnEmptyPage() {
    givenOrderInserted("order-1", CREATED_AT);
    var input = new GetAuditLogListInput().setPage(Integer.MAX_VALUE).setSize(1);

    var output = getAuditLogList.execute(input);

    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    assertThat(output.getDto()).isEmpty();
    assertThat(output.getTotal()).isOne();
  }

  @ParameterizedTest(name = "rejects page={0}, size={1}")
  @CsvSource({
    "-1, 1",
    "0, 0",
    "0, -1",
    "1073741824, 2" // The first offset above
    // Integer.MAX_VALUE
  })
  void execute_rejectsInvalidPagination(int page, int size) {
    var input = new GetAuditLogListInput().setPage(page).setSize(size);

    var output = getAuditLogList.execute(input);

    assertThat(output.getExitCode()).isEqualTo(ExitCode.FAILURE);
    assertThat(output.getErrorCode()).isEqualTo(AuditLogUseCaseErrorCode.INVALID_PAGINATION);
  }

  @Test
  void execute_requiresAnInput() {
    assertThatThrownBy(() -> getAuditLogList.execute(null))
        .isInstanceOf(PreconditionViolationException.class)
        .hasMessageContaining("[input]");
  }

  private long givenOrderInserted(String orderId, Instant occurredOn) {
    String snapshot = "{\"id\":\"%s\",\"status\":\"PENDING\"}".formatted(orderId);
    return givenAuditLog(
        new RecordChanged(
            UUID.randomUUID(),
            "orders",
            orderId,
            Action.INSERT,
            null,
            snapshot,
            "system",
            occurredOn));
  }

  private long givenAuditLog(RecordChanged event) {
    var input = DomainEventDataInput.create().setEvent(externalEventMapper.toData(event));
    var output = materializeAuditLog.execute(input);
    assertThat(output.getExitCode()).isEqualTo(ExitCode.SUCCESS);
    return Long.parseLong(output.getId());
  }
}
