package io.plutex.tasks;

import io.plutex.integration.common.api.env.Env;
import io.plutex.integration.message.api.outbox.RelayOutbox;
import io.plutex.integration.message.api.outbox.RelayOutbox.RelayOutboxInput;
import io.plutex.integration.message.api.outbox.RelayOutbox.RelayOutboxOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RelayOutboxTask {
  private static final Logger log = LoggerFactory.getLogger(RelayOutboxTask.class);
  private final int batchSize;
  private final RelayOutbox relayOutbox;

  public RelayOutboxTask(RelayOutbox relayOutbox, Env env) {
    this.relayOutbox = relayOutbox;
    this.batchSize = env.getMessaging().getOutbox().getBatchSize();
  }

  @Scheduled(fixedDelay = 5_000)
  public void run() {
    RelayOutboxInput input = new RelayOutboxInput();
    RelayOutboxOutput output = relayOutbox.execute(input.setBatchSize(batchSize));

    int successCount = output.getSuccessCount();
    int failedCount = output.getFailedCount();
    if (output.isFailure()) {
      log.error(
          "Outbox relay failed: errorCode={}, successCount={}, failedCount={}, message={}",
          output.getErrorCode(),
          successCount,
          failedCount,
          output.getMessage());
      return;
    }

    if (failedCount > 0) {
      log.warn(
          "Outbox relay completed with failures: successCount={}, failedCount={}",
          successCount,
          failedCount);
      return;
    }

    if (successCount > 0) {
      log.info("Outbox relay completed: successCount={}", successCount);
    }
  }
}
