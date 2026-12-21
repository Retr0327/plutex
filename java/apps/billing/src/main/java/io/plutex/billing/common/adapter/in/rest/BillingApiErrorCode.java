package io.plutex.billing.common.adapter.in.rest;

import io.plutex.integration.contract.api.rest.ApiErrorCode;

public enum BillingApiErrorCode implements ApiErrorCode {
  ORDER_NOT_FOUND(404, "Order not found"),
  ORDER_ALREADY_EXISTS(409, "Order already exists");

  private static final String DOMAIN = "BILLING";
  private final int httpStatus;
  private final String message;

  BillingApiErrorCode(int httpStatus, String message) {
    this.httpStatus = httpStatus;
    this.message = message;
  }

  @Override
  public String value() {
    return DOMAIN + "." + name();
  }

  @Override
  public int httpStatus() {
    return httpStatus;
  }

  @Override
  public String message() {
    return message;
  }
}
