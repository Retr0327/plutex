package io.plutex.integration.common.api.rest;

public interface ApiErrorCode {
  String value();

  int httpStatus();

  String message();
}
