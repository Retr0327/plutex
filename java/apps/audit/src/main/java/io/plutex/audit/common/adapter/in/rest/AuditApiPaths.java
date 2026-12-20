package io.plutex.audit.common.adapter.in.rest;

public final class AuditApiPaths {
  private static final String DOMAIN = "/audit";
  private static final String V1 = "/v1" + DOMAIN;

  private AuditApiPaths() {}

  public static final class Logs {
    private static final String BASE = V1 + "/logs";
    public static final String LIST = BASE;

    private Logs() {}
  }
}
