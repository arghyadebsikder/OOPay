package com.oopay.payment;

import java.math.BigDecimal;

public interface FeePolicy {
  BigDecimal calculate(BigDecimal amount);
}
