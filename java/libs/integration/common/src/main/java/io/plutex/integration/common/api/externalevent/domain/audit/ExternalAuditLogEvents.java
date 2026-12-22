package io.plutex.integration.common.api.externalevent.domain.audit;

import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEvent;
import io.plutex.core.ddd.usecase.port.inout.domainevent.ExternalDomainEventTypeMapper;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public sealed interface ExternalAuditLogEvents extends ExternalDomainEvent {
  String MAPPING_TYPE_PREFIX = "external.audit.log.";

  enum Action {
    INSERT,
    UPDATE
  }

  record RecordChanged(
      UUID id,
      String tableName,
      String tableId,
      Action action,
      String previousSnapshot,
      String snapshot,
      String changedBy,
      Instant occurredOn)
      implements ExternalAuditLogEvents {

    @Override
    public String source() {
      return tableName + "-" + tableId;
    }

    @Override
    public Map<String, String> metadata() {
      return Map.of();
    }
  }

  static ExternalDomainEventTypeMapper mapper() {
    var mapper = ExternalDomainEventTypeMapper.create();
    mapper.put(MAPPING_TYPE_PREFIX + RecordChanged.class.getSimpleName(), RecordChanged.class);
    return mapper;
  }
}
