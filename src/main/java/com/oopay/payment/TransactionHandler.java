package com.oopay.payment;

import com.oopay.domain.*;

public interface TransactionHandler {
  TransactionType type();

  PaymentTransaction process(TransactionRequest request);
}
