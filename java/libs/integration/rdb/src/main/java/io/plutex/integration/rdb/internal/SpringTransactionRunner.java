package io.plutex.integration.rdb.internal;

import io.plutex.integration.rdb.api.TransactionRunner;
import java.util.Objects;
import java.util.function.Function;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionOperations;

final class SpringTransactionRunner implements TransactionRunner {
  private final TransactionOperations transactionOperations;

  public SpringTransactionRunner(TransactionOperations transactionOperations) {
    this.transactionOperations = Objects.requireNonNull(transactionOperations);
  }

  @Override
  public <T> T run(Function<Control, T> work) {
    return this.transactionOperations.execute(status -> work.apply(new StatusControl(status)));
  }

  private record StatusControl(TransactionStatus status) implements Control {
    @Override
    public void setRollbackOnly() {
      this.status.setRollbackOnly();
    }

    @Override
    public boolean isRollbackOnly() {
      return this.status.isRollbackOnly();
    }
  }
}
