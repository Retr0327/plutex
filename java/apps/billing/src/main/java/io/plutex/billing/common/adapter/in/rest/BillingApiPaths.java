package io.plutex.billing.common.adapter.in.rest;

public final class BillingApiPaths {
  private static final String DOMAIN = "/billing";
  private static final String V1 = "/v1" + DOMAIN;

  private BillingApiPaths() {}

  public static final class Orders {
    private static final String BASE = V1 + "/orders";
    public static final String CREATE = BASE;
    public static final String GET = BASE + "/{orderId}";
    public static final String UPDATE = BASE + "/{orderId}";

    private Orders() {}
  }
}
