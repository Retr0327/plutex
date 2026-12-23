package io.plutex.integration.message.internal.inbox.internal.persistence.entity.converter;

import io.plutex.integration.message.internal.inbox.internal.persistence.entity.InboxStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Objects;

@Converter
public class InboxStatusConverter implements AttributeConverter<InboxStatus, Integer> {
  @Override
  public Integer convertToDatabaseColumn(InboxStatus status) {
    return Objects.isNull(status) ? null : status.getValue();
  }

  @Override
  public InboxStatus convertToEntityAttribute(Integer value) {
    return Objects.isNull(value) ? null : InboxStatus.fromValue(value);
  }
}
