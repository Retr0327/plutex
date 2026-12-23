package io.plutex.integration.message.testing.api.inbox;

import java.util.UUID;

/** Checks the persisted inbox entry for one event and one consumer. */
public interface InboxAssertions {
  void assertProcessed(UUID eventId, String consumer);

  void assertRetryWaiting(UUID eventId, String consumer, int attemptCount);

  void assertQuarantined(UUID eventId, String consumer, int attemptCount);

  void assertNoEntry(UUID eventId, String consumer);
}
