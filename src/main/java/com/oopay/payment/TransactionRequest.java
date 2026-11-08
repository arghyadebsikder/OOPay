package com.oopay.payment;

import com.oopay.domain.TransactionType;
import java.math.BigDecimal;
import java.util.*;

public record TransactionRequest(
    TransactionType type,
    UUID userId,
    UUID fromAccountId,
    UUID toAccountId,
    BigDecimal amount,
    String note,
    String reference,
    String channel,
    Map<String, String> details,
    String idempotencyKey) {
  public TransactionRequest {
    details = details == null ? Map.of() : Map.copyOf(details);
  }
}
