package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.AccountRepository;
import org.springframework.stereotype.Component;

@Component
public class AdminAdjustmentHandler extends AbstractTransactionHandler {
  private final AccountRepository accounts;

  public AdminAdjustmentHandler(PaymentEngine engine, AccountRepository accounts) {
    super(engine);
    this.accounts = accounts;
  }

  public TransactionType type() {
    return TransactionType.ADMIN_ADJUSTMENT;
  }

  protected void validate(TransactionRequest r) {
    if (r.note() == null || r.note().isBlank())
      throw new PaymentException("Add a reason for the adjustment.");
    if (!"Demo funding".equals(accounts.findById(r.fromAccountId()).orElseThrow().getName())
        && !"Demo funding".equals(accounts.findById(r.toAccountId()).orElseThrow().getName()))
      throw new PaymentException("Adjustments must use the demo funding account.");
  }
}
