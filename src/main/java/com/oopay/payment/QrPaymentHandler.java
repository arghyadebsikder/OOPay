package com.oopay.payment;

import com.oopay.domain.*;
import org.springframework.stereotype.Component;

@Component
public class QrPaymentHandler extends AbstractTransactionHandler {
  private final PartnerPaymentValidator validator;

  public QrPaymentHandler(PaymentEngine engine, PartnerPaymentValidator validator) {
    super(engine);
    this.validator = validator;
  }

  public TransactionType type() {
    return TransactionType.QR_PAY;
  }

  protected void validate(TransactionRequest request) {
    validator.validate(request, "MERCHANT");
  }

  protected void afterPayment(TransactionRequest request, PaymentTransaction transaction) {
    validator.record(request, transaction);
  }
}
