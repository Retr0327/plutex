package io.plutex.billing.order.adapter.out.persistence.jpa;

import io.plutex.billing.order.usecase.port.out.OrderData;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface OrderJpaRepository extends JpaRepository<OrderData, String> {
  @Modifying
  @Query(
      value =
          """
          INSERT INTO orders (
              id,
              customer_name,
              status,
              version,
              updated_at,
              created_at
          ) VALUES (
              :#{#orderData.id},
              :#{#orderData.customerName},
              :#{#orderData.status},
              :nextVersion,
              :#{#orderData.updatedAt},
              :#{#orderData.createdAt}
          )
          """,
      nativeQuery = true)
  void insert(@Param("orderData") OrderData orderData, @Param("nextVersion") long nextVersion);

  @Modifying
  @Query(
      value =
          """
          UPDATE orders
          SET customer_name = :#{#orderData.customerName},
              status = :#{#orderData.status},
              updated_at = :#{#orderData.updatedAt},
              version = :nextVersion
          WHERE id = :#{#orderData.id}
            AND version = :expectedVersion
          """,
      nativeQuery = true)
  int cas(
      @Param("orderData") OrderData orderData,
      @Param("expectedVersion") long expectedVersion,
      @Param("nextVersion") long nextVersion);

  @Modifying
  @Query(
      value =
          """
          DELETE FROM orders
          WHERE id = :id
            AND version = :expectedVersion
          """,
      nativeQuery = true)
  int cad(@Param("id") String id, @Param("expectedVersion") long expectedVersion);

  @EntityGraph(attributePaths = "items")
  @Transactional(readOnly = true)
  Optional<OrderData> findWithItemsById(String id);

  @EntityGraph(attributePaths = "items")
  @Transactional(readOnly = true)
  List<OrderData> findWithItemsByCustomerNameOrderByCreatedAtDescIdDesc(String customerName);

  @Transactional(readOnly = true)
  boolean existsById(String id);
}
