package io.plutex.audit.common.adapter.in.messaging;

public class AuditMessagingQueues {
  private static final String DOMAIN = "audit.";

  private AuditMessagingQueues() {}

  public static final class ExternalDomainEvent {
    private static final String BASE = DOMAIN + "external.";
    public static final String LOG_APPEND = BASE + "log.append";

    private ExternalDomainEvent() {}
  }
}
