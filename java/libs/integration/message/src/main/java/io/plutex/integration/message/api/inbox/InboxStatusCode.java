package io.plutex.integration.message.api.inbox;

public enum InboxStatusCode {
  PENDING(1),
  PROCESSED(2),
  RETRY_WAIT(3),
  QUARANTINED(4);

  private final int value;

  InboxStatusCode(int value) {
    this.value = value;
  }

  public int getValue() {
    return value;
  }

  public static InboxStatusCode fromValue(int value) {
    for (InboxStatusCode code : values()) {
      if (code.value == value) {
        return code;
      }
    }
    throw new IllegalArgumentException("Unknown inbox status: " + value);
  }
}
