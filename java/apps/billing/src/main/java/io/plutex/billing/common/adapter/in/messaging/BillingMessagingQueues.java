package io.plutex.billing.common.adapter.in.messaging;

public class BillingMessagingQueues {
  private static final String DOMAIN = "billing.";

  private BillingMessagingQueues() {}

  public static final class InternalDomainEvent {
    private static final String BASE = DOMAIN + "internal.";

    public static final String INVOICE_SYNC_FROM_ORDER = BASE + "invoice.sync-from-order";
    public static final String INVOICE_PUBLISH_RECORD_CHANGED =
        BASE + "invoice.publish-record-changed";
    public static final String ORDER_PUBLISH_RECORD_CHANGED = BASE + "order.publish-record-changed";

    private InternalDomainEvent() {}
  }
}
