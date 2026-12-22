package io.plutex.integration.common.api.env;

import java.time.Duration;
import java.util.Objects;

public final class MessagingEnv {
  private Inbox inbox;
  private Outbox outbox = new Outbox();

  public Inbox getInbox() {
    return inbox;
  }

  public void setInbox(Inbox inbox) {
    this.inbox = inbox;
  }

  public Outbox getOutbox() {
    return outbox;
  }

  public void setOutbox(Outbox outbox) {
    this.outbox = outbox;
  }

  void validate() {
    Objects.requireNonNull(inbox, "inbox env is required").validate();
    Objects.requireNonNull(outbox, "outbox env is required").validate();
  }

  public static final class Outbox {
    private int batchSize = 500;
    private int maxConcurrentGroups = 4;

    public int getBatchSize() {
      return batchSize;
    }

    public void setBatchSize(int batchSize) {
      this.batchSize = batchSize;
    }

    public int getMaxConcurrentGroups() {
      return maxConcurrentGroups;
    }

    public void setMaxConcurrentGroups(int maxConcurrentGroups) {
      this.maxConcurrentGroups = maxConcurrentGroups;
    }

    private void validate() {
      if (batchSize < 1) {
        throw new IllegalArgumentException("outbox batch-size must be >= 1");
      }
      if (maxConcurrentGroups < 1) {
        throw new IllegalArgumentException("outbox max-concurrent-groups must be >= 1");
      }
    }
  }

  public static final class Inbox {
    private int batchSize = 500;
    private Duration redeliveryDelay;
    private Duration baseBackoff;
    private Duration maxBackoff;
    private int maxAttempts;
    private int maxErrorLength;

    public int getBatchSize() {
      return batchSize;
    }

    public void setBatchSize(int batchSize) {
      this.batchSize = batchSize;
    }

    public Duration getRedeliveryDelay() {
      return redeliveryDelay;
    }

    public void setRedeliveryDelay(Duration redeliveryDelay) {
      this.redeliveryDelay = redeliveryDelay;
    }

    public Duration getBaseBackoff() {
      return baseBackoff;
    }

    public void setBaseBackoff(Duration baseBackoff) {
      this.baseBackoff = baseBackoff;
    }

    public Duration getMaxBackoff() {
      return maxBackoff;
    }

    public void setMaxBackoff(Duration maxBackoff) {
      this.maxBackoff = maxBackoff;
    }

    public int getMaxAttempts() {
      return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
      this.maxAttempts = maxAttempts;
    }

    public int getMaxErrorLength() {
      return maxErrorLength;
    }

    public void setMaxErrorLength(int maxErrorLength) {
      this.maxErrorLength = maxErrorLength;
    }

    private void validate() {
      if (batchSize < 1) {
        throw new IllegalArgumentException("inbox batch-size must be >= 1");
      }
      validateDuration("redelivery-delay", redeliveryDelay);
      validateDuration("base-backoff", baseBackoff);
      validateDuration("max-backoff", maxBackoff);

      if (maxBackoff.compareTo(baseBackoff) < 0) {
        throw new IllegalArgumentException("max-backoff must be >= base-backoff");
      }
      if (maxAttempts < 1) {
        throw new IllegalArgumentException("max-attempts must be >= 1");
      }
      if (maxErrorLength < 1 || maxErrorLength > 16_000) {
        throw new IllegalArgumentException("max-error-length must be between 1 and 16000");
      }
    }

    private static void validateDuration(String name, Duration value) {
      if (Objects.isNull(value) || value.getSeconds() < 1 || value.getNano() != 0) {
        throw new IllegalArgumentException(name + " must be a positive duration in whole seconds");
      }
      if (value.getSeconds() > (Long.MAX_VALUE >> 16)) {
        throw new IllegalArgumentException(name + " exceeds the supported duration range");
      }
    }
  }
}
