package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class PaymentFacade {
  private final HandlerRegistry handlers;
  private final UserService users;
  private final FailedPaymentService failures;

  public PaymentFacade(HandlerRegistry handlers, UserService users, FailedPaymentService failures) {
    this.handlers = handlers;
    this.users = users;
    this.failures = failures;
  }

  public PaymentTransaction pay(TransactionRequest request, String pin) {
    try {
      users.verifyPin(request.userId(), pin);
      return handlers.get(request.type()).process(request);
    } catch (PaymentException ex) {
      failures.record(request, ex.getMessage());
      throw ex;
    }
  }
}
