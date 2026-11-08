package com.oopay.service;

import java.math.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class LoanCalculator {
  public record Installment(
      int number,
      LocalDate dueDate,
      BigDecimal amount,
      BigDecimal principal,
      BigDecimal interest) {}

  public BigDecimal emi(BigDecimal principal, BigDecimal annualRate, int months) {
    if (principal.signum() <= 0 || annualRate.signum() < 0 || months < 1 || months > 360)
      throw new IllegalArgumentException("Invalid loan values.");
    MathContext mc = MathContext.DECIMAL128;
    BigDecimal rate = annualRate.divide(new BigDecimal("1200"), mc);
    if (rate.signum() == 0)
      return principal.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
    BigDecimal factor = BigDecimal.ONE.add(rate).pow(months, mc);
    return principal
        .multiply(rate, mc)
        .multiply(factor, mc)
        .divide(factor.subtract(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
  }

  public List<Installment> schedule(
      BigDecimal principal, BigDecimal annualRate, int months, LocalDate start) {
    BigDecimal payment = emi(principal, annualRate, months),
        balance = principal,
        rate = annualRate.divide(new BigDecimal("1200"), MathContext.DECIMAL128);
    List<Installment> result = new ArrayList<>();
    for (int i = 1; i <= months; i++) {
      BigDecimal interest = balance.multiply(rate).setScale(2, RoundingMode.HALF_UP);
      BigDecimal part = i == months ? balance : payment.subtract(interest).min(balance);
      result.add(new Installment(i, start.plusMonths(i), part.add(interest), part, interest));
      balance = balance.subtract(part);
    }
    return result;
  }
}
