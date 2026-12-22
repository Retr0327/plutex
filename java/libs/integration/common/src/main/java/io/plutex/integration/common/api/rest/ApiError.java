package io.plutex.integration.common.api.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError<T>(String code, String message, T data) {
  public ApiError {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(message, "message");
  }

  public static ApiError<Void> create(ApiErrorCode errorCode) {
    return create(errorCode, null);
  }

  public static <D> ApiError<D> create(ApiErrorCode errorCode, D data) {
    Objects.requireNonNull(errorCode, "code");
    return new ApiError<>(errorCode.value(), errorCode.message(), data);
  }

  public ApiError<T> withMessage(String message) {
    return new ApiError<>(code, message, data);
  }

  public <D> ApiError<D> withData(D data) {
    return new ApiError<>(code, message, data);
  }
}
