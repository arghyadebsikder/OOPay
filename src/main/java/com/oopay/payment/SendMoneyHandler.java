package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.AccountRepository;
import org.springframework.stereotype.Component;

@Component
public class SendMoneyHandler extends AbstractTransactionHandler {
  private final AccountRepository accounts;

  public SendMoneyHandler(PaymentEngine engine, AccountRepository accounts) {
    super(engine);
    this.accounts = accounts;
  }

  public TransactionType type() {
    return TransactionType.SEND_MONEY;
  }

  protected void validate(TransactionRequest r) {
    Account payer = accounts.findById(r.fromAccountId()).orElseThrow();
    Account payee = accounts.findById(r.toAccountId()).orElseThrow();
    if (!r.userId().equals(payer.getUserId()) || !"CUSTOMER".equals(payee.getType()))
      throw new PaymentException("Choose an active customer wallet.");
  }
}
