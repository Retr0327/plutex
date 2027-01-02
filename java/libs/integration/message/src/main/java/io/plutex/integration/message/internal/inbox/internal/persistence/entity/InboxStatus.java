package io.plutex.integration.message.internal.inbox.internal.persistence.entity;

import io.plutex.integration.message.api.inbox.InboxStatusCode;

public enum InboxStatus {
  PENDING(InboxStatusCode.PENDING),
  PROCESSED(InboxStatusCode.PROCESSED),
  RETRY_WAIT(InboxStatusCode.RETRY_WAIT),
  QUARANTINED(InboxStatusCode.QUARANTINED);

  private final int value;

  InboxStatus(InboxStatusCode code) {
    this.value = code.getValue();
  }

  public int getValue() {
    return value;
  }

  public static InboxStatus fromValue(int value) {
    for (InboxStatus status : values()) {
      if (status.value == value) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown inbox status: " + value);
  }
}
