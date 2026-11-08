package com.oopay.payment;

import java.math.*;

public record SlabFee(BigDecimal threshold, BigDecimal fee) implements FeePolicy {
  public BigDecimal calculate(BigDecimal amount) {
    return (amount.compareTo(threshold) <= 0 ? BigDecimal.ZERO : fee)
        .setScale(2, RoundingMode.HALF_UP);
  }
}
