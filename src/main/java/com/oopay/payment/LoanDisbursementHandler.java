package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.AccountRepository;
import org.springframework.stereotype.Component;

@Component
public class LoanDisbursementHandler extends AbstractTransactionHandler {
  private final AccountRepository accounts;

  public LoanDisbursementHandler(PaymentEngine engine, AccountRepository accounts) {
    super(engine);
    this.accounts = accounts;
  }

  public TransactionType type() {
    return TransactionType.LOAN_DISBURSEMENT;
  }

  protected void validate(TransactionRequest r) {
    if (!"Loan pool".equals(accounts.findById(r.fromAccountId()).orElseThrow().getName())
        || !r.userId().equals(accounts.findById(r.toAccountId()).orElseThrow().getUserId()))
      throw new PaymentException("Invalid disbursement accounts.");
  }
}
