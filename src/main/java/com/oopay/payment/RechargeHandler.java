package com.oopay.payment;

import com.oopay.domain.*;
import org.springframework.stereotype.Component;

@Component
public class RechargeHandler extends AbstractTransactionHandler {
  private final PartnerPaymentValidator validator;

  public RechargeHandler(PaymentEngine engine, PartnerPaymentValidator validator) {
    super(engine);
    this.validator = validator;
  }

  public TransactionType type() {
    return TransactionType.RECHARGE;
  }

  protected void validate(TransactionRequest request) {
    validator.validate(request, "OPERATOR");
  }

  protected void afterPayment(TransactionRequest request, PaymentTransaction transaction) {
    validator.record(request, transaction);
  }
}
