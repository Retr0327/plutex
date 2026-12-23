package io.plutex.integration.message.internal.inbox.internal.persistence.jpa;

import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxEntity;
import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface InboxJpaRepository extends JpaRepository<InboxEntity, Long> {
  boolean existsByEventIdAndConsumer(String eventId, String consumer);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<InboxEntity> findForUpdateByEventIdAndConsumer(String eventId, String consumer);

  @Query(
      """
      SELECT i FROM InboxEntity i
      WHERE i.status IN :statuses AND i.nextRetryAt <= :cutoff
      ORDER BY i.nextRetryAt ASC, i.id ASC
      """)
  List<InboxEntity> findDue(
      @Param("statuses") Collection<InboxStatus> statuses,
      @Param("cutoff") long cutoff,
      Pageable pageable);

  @Transactional
  @Modifying
  @Query(
      """
      UPDATE InboxEntity i
      SET i.status = :pending, i.nextRetryAt = :redeliverAt
      WHERE i.id = :id AND i.status IN :statuses AND i.nextRetryAt <= :cutoff
      """)
  int prepareRedelivery(
      @Param("id") long id,
      @Param("pending") InboxStatus pending,
      @Param("statuses") Collection<InboxStatus> statuses,
      @Param("cutoff") long cutoff,
      @Param("redeliverAt") long redeliverAt);
}
