package io.plutex.billing.order.adapter.out.persistence.repository;

import io.plutex.billing.order.adapter.out.persistence.jpa.OrderItemJpaRepository;
import io.plutex.billing.order.adapter.out.persistence.jpa.OrderJpaRepository;
import io.plutex.billing.order.usecase.port.out.OrderData;
import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeer;
import io.plutex.core.ddd.usecase.port.out.repository.impl.RepositoryPeerException;
import java.util.Objects;
import java.util.Optional;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;

public class OrderRepositoryPeer implements RepositoryPeer<OrderData, String> {
  private final OrderJpaRepository orderJpaRepository;
  private final OrderItemJpaRepository orderItemJpaRepository;

  public OrderRepositoryPeer(
      OrderJpaRepository orderJpaRepository, OrderItemJpaRepository orderItemJpaRepository) {
    this.orderJpaRepository = Objects.requireNonNull(orderJpaRepository);
    this.orderItemJpaRepository = Objects.requireNonNull(orderItemJpaRepository);
  }

  @Override
  public Optional<OrderData> findById(String id) {
    try {
      return Objects.isNull(id) ? Optional.empty() : orderJpaRepository.findWithItemsById(id);
    } catch (DataAccessException e) {
      throw new RepositoryPeerException("Failed to get order [orderId=%s]".formatted(id), e);
    }
  }

  @Override
  @Transactional
  public void save(OrderData orderData) {
    long version = orderData.getVersion();
    long nextVersion = orderData.getNextVersion();

    try {
      if (!orderData.isPersisted()) {
        orderJpaRepository.insert(orderData, nextVersion);
      } else {
        int affectedRows = orderJpaRepository.cas(orderData, version, nextVersion);
        if (affectedRows != 1) {
          throw new RepositoryPeerException(
              RepositoryPeerException.OPTIMISTIC_LOCKING_FAILURE,
              new IllegalStateException(
                  "Order %s expected version %d, affected rows %d"
                      .formatted(orderData.getId(), version, affectedRows)));
        }
      }

      if (!orderData.getRemovedItemIds().isEmpty()) {
        orderItemJpaRepository.deleteAllByIdInBatch(orderData.getRemovedItemIds());
      }
      if (!orderData.getItemsToSave().isEmpty()) {
        orderItemJpaRepository.saveAll(orderData.getItemsToSave());
      }
    } catch (DataAccessException e) {
      throw new RepositoryPeerException(
          "Failed to save order [orderId=%s, version=%d, nextVersion=%d]"
              .formatted(orderData.getId(), version, nextVersion),
          e);
    }

    orderData.setVersion(nextVersion);
  }

  @Override
  @Transactional
  public void delete(OrderData orderData) {
    try {
      int affectedRows = orderJpaRepository.cad(orderData.getId(), orderData.getVersion());
      if (affectedRows != 1) {
        throw new RepositoryPeerException(
            RepositoryPeerException.OPTIMISTIC_LOCKING_FAILURE,
            new IllegalStateException(
                "Order %s expected version %d, affected rows %d"
                    .formatted(orderData.getId(), orderData.getVersion(), affectedRows)));
      }
    } catch (DataAccessException e) {
      throw new RepositoryPeerException(
          "Failed to delete order [orderId=%s, versoin=%d]"
              .formatted(orderData.getId(), orderData.getVersion()),
          e);
    }
  }
}
