package com.oopay.domain;

public record MobileNumber(String value) {
  public MobileNumber {
    if (value == null || !value.matches("01[0-9]{9}"))
      throw new IllegalArgumentException("Enter an 11-digit mobile number starting with 01.");
  }

  public String masked() {
    return value.substring(0, 3) + "*****" + value.substring(8);
  }
}
