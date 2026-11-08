package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.AccountRepository;
import org.springframework.stereotype.Component;

@Component
public class AddMoneyHandler extends AbstractTransactionHandler {
  private final AccountRepository accounts;

  public AddMoneyHandler(PaymentEngine engine, AccountRepository accounts) {
    super(engine);
    this.accounts = accounts;
  }

  public TransactionType type() {
    return TransactionType.ADD_MONEY;
  }

  protected void validate(TransactionRequest r) {
    if (!"Demo funding".equals(accounts.findById(r.fromAccountId()).orElseThrow().getName())
        || !r.userId().equals(accounts.findById(r.toAccountId()).orElseThrow().getUserId()))
      throw new PaymentException("Choose your own wallet to add funds.");
  }
}
