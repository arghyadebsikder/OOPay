package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.*;
import com.oopay.repository.ChargeRuleRepository;
import java.math.*;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class FeeService {
  private final ChargeRuleRepository rules;

  public FeeService(ChargeRuleRepository rules) {
    this.rules = rules;
  }

  public ChargeRule rule(TransactionType type) {
    return rules
        .findByTrxType(type)
        .orElseThrow(() -> new PaymentException("This payment service is not configured."));
  }

  public BigDecimal fee(TransactionType type, BigDecimal amount) {
    var r = rule(type);
    FeePolicy p =
        switch (r.getFeeKind()) {
          case "PERCENT" -> new PercentFee(r.getPercent(), r.getMinFee(), r.getMaxFee());
          case "SLAB" -> new SlabFee(new BigDecimal("1000"), r.getFlatAmount());
          default -> new FlatFee(r.getFlatAmount());
        };
    return p.calculate(amount);
  }

  public List<ChargeRule> all() {
    return rules.findAll();
  }

  public void check(ChargeRule r, BigDecimal amount, BigDecimal day, BigDecimal month) {
    if (amount == null
        || amount.scale() > 2
        || amount.compareTo(r.getMinAmount()) < 0
        || amount.compareTo(r.getMaxAmount()) > 0)
      throw new LimitExceededException(
          "Enter an amount between " + r.getMinAmount() + " and " + r.getMaxAmount() + " BDT.");
    if (r.getDailyLimit().signum() > 0 && day.add(amount).compareTo(r.getDailyLimit()) > 0)
      throw new LimitExceededException("This payment exceeds your daily limit.");
    if (r.getMonthlyLimit().signum() > 0 && month.add(amount).compareTo(r.getMonthlyLimit()) > 0)
      throw new LimitExceededException("This payment exceeds your monthly limit.");
  }
}
