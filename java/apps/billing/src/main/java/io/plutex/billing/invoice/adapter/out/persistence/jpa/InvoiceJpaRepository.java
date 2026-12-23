package io.plutex.billing.invoice.adapter.out.persistence.jpa;

import io.plutex.billing.invoice.usecase.port.out.InvoiceData;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface InvoiceJpaRepository extends JpaRepository<InvoiceData, Long> {
  @Transactional(readOnly = true)
  Optional<InvoiceData> findById(Long id);

  @Transactional(readOnly = true)
  @Query(value = "SELECT id FROM invoices WHERE order_id = :orderId", nativeQuery = true)
  Optional<Long> findIdByOrderId(@Param("orderId") String orderId);
}
