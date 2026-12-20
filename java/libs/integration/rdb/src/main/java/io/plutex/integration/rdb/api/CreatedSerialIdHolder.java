package io.plutex.integration.rdb.api;

import java.util.Optional;

/**
 * {@code CreatedSerialIdHolder} records database-generated IDs for newly inserted rows so callers
 * can retrieve them by row data type within the same transaction.
 *
 * <p>The holder keeps only the most recently recorded ID for each type and clears all recorded IDs
 * when the transaction completes.
 */
public interface CreatedSerialIdHolder {
  /** Returns the ID recorded for {@code dataType} in this transaction, or empty if absent. */
  Optional<Long> get(Class<?> dataType);

  /**
   * Records the database-generated ID of a newly inserted {@code dataType} row, replacing any ID
   * previously recorded for that type in this transaction.
   *
   * @throws IllegalStateException if no transaction synchronization is active
   */
  void put(Class<?> dataType, Long id);
}
