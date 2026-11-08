package com.oopay.exception;

public class InvalidPinException extends PaymentException {
  public InvalidPinException(String message) {
    super(message);
  }
}
