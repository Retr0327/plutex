package io.plutex.integration.message.internal.rabbitmq;

public final class RabbitExchanges {
  private static final String PREFIX = "plutex.";

  public static final String INTERNAL_DOMAIN_EVENTS = PREFIX + "internal.domain-events.topic";
  public static final String EXTERNAL_DOMAIN_EVENTS = PREFIX + "external.domain-events.topic";

  private RabbitExchanges() {}
}
