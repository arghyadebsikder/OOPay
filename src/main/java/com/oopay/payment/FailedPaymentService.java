package com.oopay.payment;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.repository.PaymentTransactionRepository;
import com.oopay.util.Ids;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class FailedPaymentService {
  private final PaymentTransactionRepository transactions;
  private final AuditService audit;

  public FailedPaymentService(PaymentTransactionRepository transactions, AuditService audit) {
    this.transactions = transactions;
    this.audit = audit;
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void record(TransactionRequest r, String reason) {
    PaymentTransaction t = new PaymentTransaction();
    t.setTrxId(Ids.transaction());
    t.setType(r.type());
    t.setStatus("FAILED");
    t.setAmount(r.amount());
    t.setFee(BigDecimal.ZERO);
    t.setFromAccountId(r.fromAccountId());
    t.setToAccountId(r.toAccountId());
    t.setActorUserId(r.userId());
    t.setNote(reason);
    t.setChannel(r.channel());
    t.setDetails(Map.of("reason", reason));
    t.setIdempotencyKey("failed-" + UUID.randomUUID());
    transactions.save(t);
    audit.log(
        "TRANSACTION",
        r.type().name(),
        "Transaction",
        t.getTrxId(),
        "FAILED",
        Map.of("reason", reason));
  }
}
