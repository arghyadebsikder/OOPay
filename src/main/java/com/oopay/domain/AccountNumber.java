package com.oopay.domain;

public record AccountNumber(String value) {
  public AccountNumber {
    if (value == null || !value.matches("[0-9]{12}"))
      throw new IllegalArgumentException("Account numbers have 12 digits.");
  }
}
