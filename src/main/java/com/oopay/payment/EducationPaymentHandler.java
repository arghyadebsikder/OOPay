package com.oopay.payment;

import com.oopay.domain.*;
import org.springframework.stereotype.Component;

@Component
public class EducationPaymentHandler extends AbstractTransactionHandler {
  private final PartnerPaymentValidator validator;

  public EducationPaymentHandler(PaymentEngine engine, PartnerPaymentValidator validator) {
    super(engine);
    this.validator = validator;
  }

  public TransactionType type() {
    return TransactionType.EDU_PAY;
  }

  protected void validate(TransactionRequest request) {
    validator.validate(request, "INSTITUTION");
  }

  protected void afterPayment(TransactionRequest request, PaymentTransaction transaction) {
    validator.record(request, transaction);
  }
}
