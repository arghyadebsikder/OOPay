package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import org.springframework.transaction.annotation.Transactional;

/** Template Method: every concrete handler shares exactly the same atomic money pipeline. */
public abstract class AbstractTransactionHandler implements TransactionHandler {
  protected final PaymentEngine engine;

  protected AbstractTransactionHandler(PaymentEngine engine) {
    this.engine = engine;
  }

  @Override
  @Transactional
  public PaymentTransaction process(TransactionRequest request) {
    if (request.type() != type())
      throw new PaymentException("Payment type does not match the handler.");
    // Locks are acquired in UUID order before checking idempotency, balance or limits.
    var accounts = engine.lockAccounts(request);
    var previous = engine.previous(request);
    if (previous.isPresent()) return previous.get();
    validate(request);
    engine.checkLimits(request);
    var fee = engine.calculateFee(request);
    var transaction = engine.moveMoney(request, fee, accounts);
    afterPayment(request, transaction);
    engine.createReceipt(transaction);
    engine.publish(transaction);
    return transaction;
  }

  protected abstract void validate(TransactionRequest request);

  protected void afterPayment(TransactionRequest request, PaymentTransaction transaction) {}
}
