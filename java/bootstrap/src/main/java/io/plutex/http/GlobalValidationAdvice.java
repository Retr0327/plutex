package io.plutex.http;

import io.plutex.integration.common.api.rest.ApiError;
import io.plutex.integration.common.api.rest.CommonApiErrorCode;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalValidationAdvice {
  @ExceptionHandler(BindException.class)
  public ResponseEntity<ApiError<Void>> handleBindException(BindException exception) {
    CommonApiErrorCode code = CommonApiErrorCode.REQUEST_VALIDATION_FAILED;
    var error = ApiError.create(code);

    for (ObjectError objectError : exception.getAllErrors()) {
      String message = objectError.getDefaultMessage();
      if (Objects.nonNull(message)) {
        error = error.withMessage(message);
        break;
      }
    }

    return ResponseEntity.status(code.httpStatus()).body(error);
  }
}
