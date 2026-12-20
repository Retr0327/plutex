package io.plutex.integration.rdb.internal;

import io.plutex.integration.rdb.api.CreatedSerialIdHolder;
import java.util.Objects;
import java.util.Optional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

final class SpringCreatedSerialIdHolder implements CreatedSerialIdHolder {
  @Override
  public Optional<Long> get(Class<?> dataType) {
    Objects.requireNonNull(dataType, "dataType");
    Object id = TransactionSynchronizationManager.getResource(new Key(dataType));
    return Optional.ofNullable(id).map(Long.class::cast);
  }

  @Override
  public void put(Class<?> dataType, Long id) {
    Objects.requireNonNull(dataType, "dataType");
    Objects.requireNonNull(id, "id");
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      throw new IllegalStateException(
          "CreatedSerialIdHolder.put requires an active transaction: " + dataType.getSimpleName());
    }

    Key key = new Key(dataType);
    Object previousId = TransactionSynchronizationManager.unbindResourceIfPossible(key);
    if (Objects.isNull(previousId)) {
      TransactionSynchronizationManager.registerSynchronization(new UnbindOnCompletion(key));
    }
    TransactionSynchronizationManager.bindResource(key, id);
  }

  private record Key(Class<?> dataType) {}

  private record UnbindOnCompletion(Key key) implements TransactionSynchronization {
    @Override
    public void afterCompletion(int status) {
      TransactionSynchronizationManager.unbindResourceIfPossible(key);
    }
  }
}
