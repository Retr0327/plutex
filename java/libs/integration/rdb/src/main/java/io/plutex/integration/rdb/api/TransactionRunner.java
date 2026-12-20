package io.plutex.integration.rdb.api;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * {@code TransactionRunner} is an out-port that runs a block of port calls in one transaction.
 *
 * <p>The transaction rolls back when {@code work} throws or calls {@link
 * Control#setRollbackOnly()}. When the work joins an enclosing transaction, {@code
 * setRollbackOnly()} also marks that transaction, causing its commit to fail.
 */
public interface TransactionRunner {
  <T> T run(Function<Control, T> work);

  default <T> T run(Supplier<T> work) {
    Objects.requireNonNull(work, "work");
    return run(control -> work.get());
  }

  default <T> T runAndRollbackIf(Supplier<T> work, Predicate<? super T> rollbackIf) {
    Objects.requireNonNull(work, "work");
    Objects.requireNonNull(rollbackIf, "rollbackIf");
    return run(
        control -> {
          T result = work.get();
          if (rollbackIf.test(result)) {
            control.setRollbackOnly();
          }
          return result;
        });
  }

  /** Gives the callback access to the transaction's rollback-only flag. */
  interface Control {
    void setRollbackOnly();

    boolean isRollbackOnly();
  }
}
