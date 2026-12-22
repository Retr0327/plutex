package io.plutex.integration.common.api.rest;

public enum CommonApiErrorCode implements ApiErrorCode {
  REQUEST_VALIDATION_FAILED(400, "Request validation failed"),
  VALIDATION_FAILED(400, "Validation failed"),
  CONFLICT(409, "Request conflicts with current state"),
  INTERNAL_SERVER_ERROR(500, "Internal server error");

  private final int httpStatus;
  private final String message;
  private static final String PREFIX = "COMMON";

  CommonApiErrorCode(int httpStatus, String message) {
    this.httpStatus = httpStatus;
    this.message = message;
  }

  @Override
  public String value() {
    return PREFIX + "." + name();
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
