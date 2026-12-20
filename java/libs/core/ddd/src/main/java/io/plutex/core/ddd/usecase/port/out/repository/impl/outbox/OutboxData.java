package io.plutex.core.ddd.usecase.port.out.repository.impl.outbox;

import io.plutex.core.ddd.usecase.port.inout.domainevent.DomainEventData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.AggregateRootData;
import java.util.List;

/**
 * {@code OutboxData} represents aggregate row data together with the {@link DomainEventData}
 * records that an {@link OutboxRepositoryPeer} writes to the outbox in the same transaction as the
 * aggregate state.
 *
 * @param <ID> the type of the row identifier
 */
public abstract class OutboxData<ID> implements AggregateRootData<ID> {
  private List<DomainEventData> domainEventDataList;

  public List<DomainEventData> getDomainEventDataList() {
    return domainEventDataList;
  }

  public void setDomainEventDataList(List<DomainEventData> domainEventDataList) {
    this.domainEventDataList = domainEventDataList;
  }
}
