package io.plutex.integration.message.api.outbox;

import java.util.Objects;

/**
 * {@code RelayOutbox} sends up to the requested number of pending outbox events to the internal
 * domain event publisher. It marks entries as published when the publisher accepts them and leaves
 * failed entries pending for retry.
 */
public interface RelayOutbox {
  RelayOutboxOutput execute(RelayOutboxInput input);

  class RelayOutboxInput {
    private Integer batchSize;

    public int getBatchSize() {
      return Objects.requireNonNull(batchSize);
    }

    public RelayOutboxInput setBatchSize(int batchSize) {
      if (batchSize < 1) {
        throw new IllegalArgumentException("batchSize must be positive");
      }
      this.batchSize = batchSize;
      return this;
    }
  }

  class RelayOutboxOutput {
    private int successCount;
    private int failedCount;
    private OutboxErrorCode errorCode;
    private String message = "";

    public static RelayOutboxOutput create() {
      return new RelayOutboxOutput();
    }

    public int getSuccessCount() {
      return successCount;
    }

    public RelayOutboxOutput setSuccessCount(int successCount) {
      this.successCount = successCount;
      return this;
    }

    public int getFailedCount() {
      return failedCount;
    }

    public RelayOutboxOutput setFailedCount(int failedCount) {
      this.failedCount = failedCount;
      return this;
    }

    public OutboxErrorCode getErrorCode() {
      return errorCode;
    }

    public RelayOutboxOutput setErrorCode(OutboxErrorCode errorCode) {
      this.errorCode = errorCode;
      return this;
    }

    public String getMessage() {
      return message;
    }

    public RelayOutboxOutput setMessage(String message) {
      this.message = message;
      return this;
    }

    public boolean isSuccess() {
      return Objects.isNull(errorCode);
    }

    public boolean isFailure() {
      return Objects.nonNull(errorCode);
    }

    public static RelayOutboxOutput succeed() {
      return create();
    }

    public static RelayOutboxOutput succeed(int successCount, int failedCount) {
      return succeed().setSuccessCount(successCount).setFailedCount(failedCount);
    }

    public static RelayOutboxOutput fail(
        int successCount, int failedCount, OutboxErrorCode errorCode, String message) {
      return create()
          .setSuccessCount(successCount)
          .setFailedCount(failedCount)
          .setErrorCode(Objects.requireNonNull(errorCode))
          .setMessage(Objects.toString(message, ""));
    }
  }
}
