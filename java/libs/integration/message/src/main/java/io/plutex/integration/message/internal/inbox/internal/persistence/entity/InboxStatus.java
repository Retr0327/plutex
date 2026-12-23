package io.plutex.integration.message.internal.inbox.internal.persistence.entity;

public enum InboxStatus {
  PENDING(1),
  PROCESSED(2),
  RETRY_WAIT(3),
  QUARANTINED(4);

  private final int value;

  InboxStatus(int value) {
    this.value = value;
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
