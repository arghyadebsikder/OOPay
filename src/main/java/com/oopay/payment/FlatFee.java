package com.oopay.payment;

import java.math.*;

public record FlatFee(BigDecimal fee) implements FeePolicy {
  public BigDecimal calculate(BigDecimal amount) {
    return fee.setScale(2, RoundingMode.HALF_UP);
  }
}
