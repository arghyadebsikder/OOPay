package com.oopay.exception;

public class AccountBlockedException extends PaymentException {
  public AccountBlockedException() {
    super("This account is blocked. Contact the demo administrator.");
  }
}
