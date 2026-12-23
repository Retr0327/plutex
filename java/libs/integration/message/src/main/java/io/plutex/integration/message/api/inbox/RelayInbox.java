package io.plutex.integration.message.api.inbox;

import java.util.Objects;

/**
 * {@code RelayInbox} redelivers due inbox events to their original consumer queues. A success
 * counts a confirmed delivery to a queue. Only the consumer can mark an inbox entry as processed.
 */
public interface RelayInbox {
  RelayInboxOutput execute(RelayInboxInput input);

  class RelayInboxInput {
    private Integer batchSize;

    public int getBatchSize() {
      return Objects.requireNonNull(batchSize, "batchSize has not been set");
    }

    public RelayInboxInput setBatchSize(int batchSize) {
      if (batchSize < 1) {
        throw new IllegalArgumentException("batchSize must be positive");
      }
      this.batchSize = batchSize;
      return this;
    }
  }

  class RelayInboxOutput {
    private int successCount;
    private int failedCount;
    private InboxErrorCode errorCode;
    private String message = "";

    public static RelayInboxOutput create() {
      return new RelayInboxOutput();
    }

    public int getSuccessCount() {
      return successCount;
    }

    public RelayInboxOutput setSuccessCount(int successCount) {
      this.successCount = successCount;
      return this;
    }

    public int getFailedCount() {
      return failedCount;
    }

    public RelayInboxOutput setFailedCount(int failedCount) {
      this.failedCount = failedCount;
      return this;
    }

    public InboxErrorCode getErrorCode() {
      return errorCode;
    }

    public RelayInboxOutput setErrorCode(InboxErrorCode errorCode) {
      this.errorCode = errorCode;
      return this;
    }

    public String getMessage() {
      return message;
    }

    public RelayInboxOutput setMessage(String message) {
      this.message = message;
      return this;
    }

    public boolean isSuccess() {
      return Objects.isNull(errorCode);
    }

    public boolean isFailure() {
      return Objects.nonNull(errorCode);
    }

    public static RelayInboxOutput succeed() {
      return create();
    }

    public static RelayInboxOutput succeed(int successCount, int failedCount) {
      return succeed().setSuccessCount(successCount).setFailedCount(failedCount);
    }

    public static RelayInboxOutput fail(
        int successCount, int failedCount, InboxErrorCode errorCode, String message) {
      return create()
          .setSuccessCount(successCount)
          .setFailedCount(failedCount)
          .setErrorCode(Objects.requireNonNull(errorCode, "errorCode"))
          .setMessage(Objects.toString(message, ""));
    }
  }
}
