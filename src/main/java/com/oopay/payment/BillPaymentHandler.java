package com.oopay.payment;

import com.oopay.domain.*;
import org.springframework.stereotype.Component;

@Component
public class BillPaymentHandler extends AbstractTransactionHandler {
  private final PartnerPaymentValidator validator;

  public BillPaymentHandler(PaymentEngine engine, PartnerPaymentValidator validator) {
    super(engine);
    this.validator = validator;
  }

  public TransactionType type() {
    return TransactionType.BILL_PAY;
  }

  protected void validate(TransactionRequest request) {
    validator.validate(request, "BILLER");
  }

  protected void afterPayment(TransactionRequest request, PaymentTransaction transaction) {
    validator.record(request, transaction);
  }
}
