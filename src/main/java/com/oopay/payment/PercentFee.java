package com.oopay.payment;

import java.math.*;

public record PercentFee(BigDecimal percent, BigDecimal minimum, BigDecimal maximum)
    implements FeePolicy {
  public BigDecimal calculate(BigDecimal amount) {
    BigDecimal value =
        amount.multiply(percent).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    return value.max(minimum).min(maximum);
  }
}
