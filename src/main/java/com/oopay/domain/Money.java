package com.oopay.domain;

import java.math.*;
import java.util.Objects;

public record Money(BigDecimal amount) {
  public Money {
    Objects.requireNonNull(amount);
    if (amount.scale() > 2) throw new IllegalArgumentException("Use at most two decimal places.");
    amount = amount.setScale(2, RoundingMode.UNNECESSARY);
  }

  public static Money of(String value) {
    return new Money(new BigDecimal(value));
  }

  public Money plus(Money other) {
    return new Money(amount.add(other.amount));
  }

  public Money minus(Money other) {
    return new Money(amount.subtract(other.amount));
  }

  public String currency() {
    return "BDT";
  }
}
