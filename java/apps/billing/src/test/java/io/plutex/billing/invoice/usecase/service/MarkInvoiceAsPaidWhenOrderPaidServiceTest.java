package io.plutex.billing.invoice.usecase.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.plutex.billing.invoice.usecase.port.in.WhenOrderPaidMarkInvoiceAsPaidReactor;
import io.plutex.billing.order.entity.OrderEvents.OrderPaid;
import io.plutex.billing.testing.BillingUseCaseTest;
import io.plutex.billing.testing.WithInvoice;
import io.plutex.billing.testing.WithOrder;
import io.plutex.core.ddd.usecase.port.in.interactor.DomainEventDataInput;
import io.plutex.core.ddd.usecase.port.in.interactor.UseCaseFailureException;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventDataBuilder;
import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.jdbc.JdbcTestUtils;

@BillingUseCaseTest
@WithOrder
@WithInvoice
class MarkInvoiceAsPaidWhenOrderPaidServiceTest {
  @Autowired
  private WhenOrderPaidMarkInvoiceAsPaidReactor markInvoiceAsPaid;

  @Autowired
  private DomainEventMapper mapper;

  @Autowired
  private JdbcTemplate jdbc;

  @Test
  void execute_preservesTheCauseWhenAnOrderPaidPayloadCannotBeRead() {
    // Given an OrderPaid payload with an invalid event ID
    var invalid =
        DomainEventDataBuilder.json(mapper.typeOf(OrderPaid.class), Map.of("id", "invalid-uuid"))
            .build();
    var input = DomainEventDataInput.create().setEvent(invalid);

    // When the invoice service tries to read the payment event
    assertThatThrownBy(() -> markInvoiceAsPaid.execute(input))
        .isInstanceOf(UseCaseFailureException.class)
        .hasCauseInstanceOf(IllegalArgumentException.class);

    // Then the failure preserves the parsing error and the outbox stays empty
    assertThat(JdbcTestUtils.countRowsInTable(jdbc, "outbox")).isZero();
  }
}
