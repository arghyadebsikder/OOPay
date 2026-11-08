package com.oopay.exception;

public class LimitExceededException extends PaymentException {
  public LimitExceededException(String message) {
    super(message);
  }
}
