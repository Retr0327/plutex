package io.plutex.billing.order.adapter.out.persistence.jpa;

import io.plutex.billing.order.usecase.port.out.OrderItemData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderItemJpaRepository extends JpaRepository<OrderItemData, Long> {}
