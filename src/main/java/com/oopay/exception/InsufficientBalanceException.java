package com.oopay.exception;

public class InsufficientBalanceException extends PaymentException {
  public InsufficientBalanceException() {
    super("Your balance does not cover the amount and fee. Add money and try again.");
  }
}
