package com.oopay.payment;

import com.oopay.domain.TransactionType;
import com.oopay.exception.PaymentException;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class HandlerRegistry {
  private final Map<TransactionType, TransactionHandler> handlers =
      new EnumMap<>(TransactionType.class);

  public HandlerRegistry(List<TransactionHandler> handlers) {
    handlers.forEach(h -> this.handlers.put(h.type(), h));
  }

  public TransactionHandler get(TransactionType type) {
    var h = handlers.get(type);
    if (h == null) throw new PaymentException("This payment type is unavailable.");
    return h;
  }
}
