package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.repository.*;
import org.slf4j.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.event.*;

@Component
public class PaymentEventListener {
  private final NotificationRepository notifications;
  private final PaymentTransactionRepository transactions;
  private final AccountRepository accounts;

  public PaymentEventListener(
      NotificationRepository notifications,
      PaymentTransactionRepository transactions,
      AccountRepository accounts) {
    this.notifications = notifications;
    this.transactions = transactions;
    this.accounts = accounts;
  }

  @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void completed(TransactionCompletedEvent event) {
    var t = transactions.findById(event.transactionId()).orElseThrow();
    if (event.userId() != null)
      notify(event.userId(), event.title(), "Your receipt for " + t.getTrxId() + " is ready.");
    accounts
        .findById(t.getToAccountId())
        .filter(a -> a.getUserId() != null && !a.getUserId().equals(event.userId()))
        .ifPresent(
            a ->
                notify(
                    a.getUserId(),
                    "Money received",
                    "You received BDT " + t.getAmount() + ". Transaction " + t.getTrxId() + "."));
    LoggerFactory.getLogger("transactions")
        .info("{} {} {} BDT fee={}", t.getTrxId(), t.getType(), t.getAmount(), t.getFee());
  }

  private void notify(java.util.UUID id, String title, String message) {
    Notification n = new Notification();
    n.setUserId(id);
    n.setTitle(title);
    n.setMessage(message);
    notifications.save(n);
  }
}
