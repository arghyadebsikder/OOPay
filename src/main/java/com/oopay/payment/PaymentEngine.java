package com.oopay.payment;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.*;
import com.oopay.receipt.ReceiptService;
import com.oopay.repository.*;
import com.oopay.service.SettingsService;
import com.oopay.util.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class PaymentEngine {
  private final AccountRepository accounts;
  private final PaymentTransactionRepository transactions;
  private final LedgerEntryRepository ledger;
  private final FeeService fees;
  private final AuditService audit;
  private final ReceiptService receipts;
  private final ApplicationEventPublisher events;
  private final SettingsService settings;
  private final UserRepository users;

  public PaymentEngine(
      AccountRepository accounts,
      PaymentTransactionRepository transactions,
      LedgerEntryRepository ledger,
      FeeService fees,
      AuditService audit,
      ReceiptService receipts,
      ApplicationEventPublisher events,
      SettingsService settings,
      UserRepository users) {
    this.accounts = accounts;
    this.transactions = transactions;
    this.ledger = ledger;
    this.fees = fees;
    this.audit = audit;
    this.receipts = receipts;
    this.events = events;
    this.settings = settings;
    this.users = users;
  }

  public Map<UUID, Account> lockAccounts(TransactionRequest r) {
    if (r.fromAccountId() == null
        || r.toAccountId() == null
        || r.fromAccountId().equals(r.toAccountId()))
      throw new PaymentException("Choose a different recipient from your own account.");
    if (r.amount() == null
        || r.amount().signum() <= 0
        || r.amount().scale() > 2
        || r.amount().precision() > 14)
      throw new PaymentException("Enter a valid positive amount with at most two decimals.");
    UUID feeId = accounts.findIdByName("Fee collection").orElseThrow();
    TreeSet<UUID> ids = new TreeSet<>(List.of(r.fromAccountId(), r.toAccountId(), feeId));
    Map<UUID, Account> result = new LinkedHashMap<>();
    for (UUID id : ids)
      result.put(
          id, accounts.lockById(id).orElseThrow(() -> new PaymentException("Account not found.")));
    return result;
  }

  public Optional<PaymentTransaction> previous(TransactionRequest r) {
    return transactions
        .findByIdempotencyKey(r.idempotencyKey())
        .map(
            t -> {
              if (!Objects.equals(t.getActorUserId(), r.userId()))
                throw new PaymentException("That payment token belongs to another session.");
              return t;
            });
  }

  public void checkLimits(TransactionRequest r) {
    if (settings.maintenance() && r.type() != TransactionType.ADMIN_ADJUSTMENT)
      throw new PaymentException(
          "Payments are temporarily paused for maintenance. Try again shortly.");
    if (r.userId() != null
        && !"ACTIVE".equals(users.findById(r.userId()).orElseThrow().getStatus()))
      throw new AccountBlockedException();
    var start = LocalDate.now(Display.DHAKA).atStartOfDay(Display.DHAKA).toInstant();
    var month =
        LocalDate.now(Display.DHAKA).withDayOfMonth(1).atStartOfDay(Display.DHAKA).toInstant();
    var history =
        transactions.findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(
            r.fromAccountId(), r.toAccountId());
    BigDecimal day = BigDecimal.ZERO, monthly = BigDecimal.ZERO;
    for (var t : history) {
      if (t.getType() != r.type()
          || !"SUCCESS".equals(t.getStatus())
          || !Objects.equals(t.getActorUserId(), r.userId())) continue;
      if (!t.getCreatedAt().isBefore(start)) day = day.add(t.getAmount());
      if (!t.getCreatedAt().isBefore(month)) monthly = monthly.add(t.getAmount());
    }
    fees.check(fees.rule(r.type()), r.amount(), day, monthly);
  }

  public BigDecimal calculateFee(TransactionRequest r) {
    if (r.type() == TransactionType.LOAN_DISBURSEMENT)
      return new BigDecimal(r.details().getOrDefault("processingFee", "0.00"));
    return fees.fee(r.type(), r.amount());
  }

  public PaymentTransaction moveMoney(
      TransactionRequest r, BigDecimal fee, Map<UUID, Account> locked) {
    Account from = locked.get(r.fromAccountId()),
        to = locked.get(r.toAccountId()),
        feeAccount =
            locked.values().stream()
                .filter(a -> "Fee collection".equals(a.getName()))
                .findFirst()
                .orElseThrow();
    BigDecimal debit =
        r.type() == TransactionType.LOAN_DISBURSEMENT ? r.amount() : r.amount().add(fee);
    BigDecimal credit =
        r.type() == TransactionType.LOAN_DISBURSEMENT ? r.amount().subtract(fee) : r.amount();
    from.debit(debit);
    to.credit(credit);
    if (fee.signum() > 0) feeAccount.credit(fee);
    PaymentTransaction t = new PaymentTransaction();
    String trx;
    do {
      trx = Ids.transaction();
    } while (transactions.findByTrxId(trx).isPresent());
    t.setTrxId(trx);
    t.setType(r.type());
    t.setStatus("SUCCESS");
    t.setAmount(r.amount());
    t.setFee(fee);
    t.setFromAccountId(from.getId());
    t.setToAccountId(to.getId());
    t.setActorUserId(r.userId());
    t.setNote(r.note());
    t.setReference(r.reference());
    t.setChannel(r.channel());
    t.setDetails(r.details());
    t.setIdempotencyKey(r.idempotencyKey());
    transactions.save(t);
    entry(t, from, "DEBIT", debit);
    entry(t, to, "CREDIT", credit);
    if (fee.signum() > 0) entry(t, feeAccount, "CREDIT", fee);
    return t;
  }

  public void entry(PaymentTransaction t, Account a, String direction, BigDecimal amount) {
    LedgerEntry e = new LedgerEntry();
    e.setTransactionId(t.getId());
    e.setAccountId(a.getId());
    e.setDirection(direction);
    e.setAmount(amount);
    e.setBalanceAfter(a.getBalance());
    ledger.save(e);
  }

  public void createReceipt(PaymentTransaction t) {
    receipts.create(t);
  }

  @org.springframework.transaction.annotation.Transactional
  public PaymentTransaction reverse(PaymentTransaction original, UUID adminId, String reason) {
    if (reason == null || reason.isBlank() || reason.length() > 300)
      throw new PaymentException("Enter a reversal reason of up to 300 characters.");
    if (Set.of(
            TransactionType.LOAN_DISBURSEMENT,
            TransactionType.LOAN_REPAYMENT,
            TransactionType.REVERSAL)
        .contains(original.getType()))
      throw new PaymentException(
          "Loan payments and reversals cannot be reversed through this action.");
    var entries = ledger.findByTransactionId(original.getId());
    Map<UUID, Account> locked = new LinkedHashMap<>();
    entries.stream()
        .map(LedgerEntry::getAccountId)
        .distinct()
        .sorted()
        .forEach(id -> locked.put(id, accounts.lockById(id).orElseThrow()));
    var existing = transactions.findByIdempotencyKey("reverse-" + original.getId());
    if (existing.isPresent()) return existing.get();
    if (!"SUCCESS".equals(original.getStatus()))
      throw new PaymentException("Only successful transactions can be reversed.");
    PaymentTransaction t = new PaymentTransaction();
    t.setTrxId(Ids.transaction());
    t.setType(TransactionType.REVERSAL);
    t.setStatus("SUCCESS");
    t.setAmount(original.getAmount());
    t.setFee(original.getFee());
    t.setFromAccountId(original.getToAccountId());
    t.setToAccountId(original.getFromAccountId());
    t.setActorUserId(adminId);
    t.setNote(reason);
    t.setReference(original.getTrxId());
    t.setChannel("WEB");
    t.setReversalOf(original.getId());
    t.setIdempotencyKey("reverse-" + original.getId());
    t.setDetails(Map.of("Original transaction", original.getTrxId()));
    transactions.save(t);
    for (var entry : entries) {
      Account a = locked.get(entry.getAccountId());
      boolean debit = "CREDIT".equals(entry.getDirection());
      if (debit) a.debit(entry.getAmount());
      else a.credit(entry.getAmount());
      entry(t, a, debit ? "DEBIT" : "CREDIT", entry.getAmount());
    }
    original.setStatus("REVERSED");
    transactions.save(original);
    createReceipt(t);
    publish(t);
    audit.log(
        "ADMIN",
        "TRX_REVERSED",
        "Transaction",
        original.getTrxId(),
        "SUCCESS",
        Map.of("reason", reason, "reversal", t.getTrxId()));
    return t;
  }

  public void publish(PaymentTransaction t) {
    audit.log(
        "TRANSACTION",
        t.getType().name(),
        "Transaction",
        t.getTrxId(),
        "SUCCESS",
        Map.of("amount", t.getAmount().toPlainString(), "fee", t.getFee().toPlainString()));
    events.publishEvent(
        new TransactionCompletedEvent(
            t.getId(), t.getActorUserId(), t.getType().getLabel() + " complete"));
  }
}
