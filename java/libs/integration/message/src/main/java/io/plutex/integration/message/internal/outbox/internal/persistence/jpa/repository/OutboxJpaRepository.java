package io.plutex.integration.message.internal.outbox.internal.persistence.jpa.repository;

import io.plutex.integration.message.internal.outbox.internal.persistence.entity.OutboxEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface OutboxJpaRepository extends JpaRepository<OutboxEntity, Long> {
  List<OutboxEntity> findByPublishedAtIsNullOrderByIdAsc(Pageable pageable);

  @Transactional
  @Modifying
  @Query(
      value =
          """
          UPDATE outbox
          SET published_at = :publishedAt
          WHERE id = :id
          """,
      nativeQuery = true)
  int markPublished(@Param("id") Long id, @Param("publishedAt") long publishedAt);

  @Transactional
  @Modifying
  @Query(
      value =
          """
          UPDATE outbox
          SET published_at = :publishedAt
          WHERE id IN (:ids)
              AND published_at IS NULL
          """,
      nativeQuery = true)
  void markPublishedBatch(@Param("ids") List<Long> ids, @Param("publishedAt") long publishedAt);
}
