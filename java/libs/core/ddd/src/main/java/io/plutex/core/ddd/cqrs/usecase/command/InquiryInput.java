package io.plutex.core.ddd.cqrs.usecase.command;

/** {@code InquiryInput} is a marker interface to represent input data of {@code Inquiry}. */
public interface InquiryInput {
  final class NullInput implements InquiryInput {}

  static NullInput ofNull() {
    return new NullInput();
  }
}
