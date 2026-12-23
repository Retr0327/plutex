package io.plutex.tasks;

import io.plutex.integration.common.api.env.Env;
import io.plutex.integration.message.api.inbox.RelayInbox;
import io.plutex.integration.message.api.inbox.RelayInbox.RelayInboxInput;
import io.plutex.integration.message.api.inbox.RelayInbox.RelayInboxOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RelayInboxTask {
  private static final Logger log = LoggerFactory.getLogger(RelayInboxTask.class);
  private final int batchSize;
  private final RelayInbox relayInbox;

  public RelayInboxTask(RelayInbox relayInbox, Env env) {
    this.relayInbox = relayInbox;
    this.batchSize = env.getMessaging().getInbox().getBatchSize();
  }

  @Scheduled(fixedDelay = 5_000)
  public void run() {
    RelayInboxInput input = new RelayInboxInput();
    RelayInboxOutput output = relayInbox.execute(input.setBatchSize(batchSize));

    int successCount = output.getSuccessCount();
    int failedCount = output.getFailedCount();
    if (output.isFailure()) {
      log.error(
          "Inbox relay failed: errorCode={}, successCount={}, failedCount={}, message={}",
          output.getErrorCode(),
          successCount,
          failedCount,
          output.getMessage());
      return;
    }

    if (failedCount > 0) {
      log.warn(
          "Inbox relay completed with failures: successCount={}, failedCount={}, firstFailure={}",
          successCount,
          failedCount,
          output.getMessage());
      return;
    }

    if (successCount > 0) {
      log.info("Inbox relay completed: successCount={}", successCount);
    }
  }
}
