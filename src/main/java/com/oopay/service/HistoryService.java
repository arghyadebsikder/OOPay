package com.oopay.service;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.*;
import com.oopay.util.Display;
import jakarta.persistence.criteria.Predicate;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class HistoryService {
  public record Row(
      PaymentTransaction transaction, String counterparty, boolean incoming, String receiptNo) {}

  private final PaymentTransactionRepository transactions;
  private final AccountRepository accounts;
  private final ReceiptRepository receipts;
  private final LedgerEntryRepository ledger;

  public HistoryService(
      PaymentTransactionRepository transactions,
      AccountRepository accounts,
      ReceiptRepository receipts,
      LedgerEntryRepository ledger) {
    this.transactions = transactions;
    this.accounts = accounts;
    this.receipts = receipts;
    this.ledger = ledger;
  }

  public PaymentTransaction get(String trxId) {
    return transactions
        .findByTrxId(trxId)
        .orElseThrow(() -> new PaymentException("Transaction not found."));
  }

  public void requireAccess(PaymentTransaction t, User user) {
    if ("ADMIN".equals(user.getRole())) return;
    UUID a = accounts.findByUserId(user.getId()).orElseThrow().getId();
    if (!a.equals(t.getFromAccountId()) && !a.equals(t.getToAccountId()))
      throw new org.springframework.security.access.AccessDeniedException(
          "This transaction belongs to another wallet.");
  }

  public PaymentTransaction byId(UUID id) {
    return transactions
        .findById(id)
        .orElseThrow(() -> new PaymentException("Transaction not found."));
  }

  public List<LedgerEntry> ledger(UUID id) {
    return ledger.findByTransactionId(id);
  }

  public Page<Row> search(UUID account, Map<String, String> filters) {
    int page = integer(filters.getOrDefault("page", "0"), 0, 100000),
        size = integer(filters.getOrDefault("size", "10"), 10, 50);
    if (!List.of(10, 20, 50).contains(size)) size = 10;
    String sort = filters.getOrDefault("sort", "newest");
    Sort order =
        switch (sort) {
          case "oldest" -> Sort.by("createdAt").ascending();
          case "highest" -> Sort.by("amount").descending();
          case "lowest" -> Sort.by("amount").ascending();
          case "type" -> Sort.by("type").ascending();
          default -> Sort.by("createdAt").descending();
        };
    return transactions
        .findAll(spec(account, filters), PageRequest.of(page, size, order.and(Sort.by("id"))))
        .map(t -> row(t, account));
  }

  public List<PaymentTransaction> export(UUID account, Map<String, String> filters) {
    return transactions.findAll(spec(account, filters), Sort.by("createdAt").ascending());
  }

  public Row row(PaymentTransaction t, UUID account) {
    boolean incoming = account != null && account.equals(t.getToAccountId());
    return new Row(
        t,
        accounts
            .findById(incoming ? t.getFromAccountId() : t.getToAccountId())
            .map(Account::getName)
            .orElse("Wallet"),
        incoming,
        receipts.findByTransactionId(t.getId()).map(Receipt::getReceiptNo).orElse(null));
  }

  private Specification<PaymentTransaction> spec(UUID account, Map<String, String> f) {
    return (r, q, b) -> {
      List<Predicate> p = new ArrayList<>();
      if (account != null)
        p.add(
            b.or(b.equal(r.get("fromAccountId"), account), b.equal(r.get("toAccountId"), account)));
      if (!f.getOrDefault("user", "").isBlank())
        p.add(b.equal(r.get("actorUserId"), UUID.fromString(f.get("user"))));
      String type = f.getOrDefault("type", "");
      if (!type.isBlank()) p.add(b.equal(r.get("type"), TransactionType.valueOf(type)));
      String status = f.getOrDefault("status", "");
      if (!status.isBlank()) p.add(b.equal(r.get("status"), status));
      if (account != null && "in".equals(f.get("direction")))
        p.add(b.equal(r.get("toAccountId"), account));
      if (account != null && "out".equals(f.get("direction")))
        p.add(b.equal(r.get("fromAccountId"), account));
      String query = f.getOrDefault("q", "").strip().toLowerCase();
      if (!query.isBlank()) {
        var ids =
            accounts.findAll().stream()
                .filter(a -> (a.getName() + " " + a.getAccountNo()).toLowerCase().contains(query))
                .map(Account::getId)
                .toList();
        p.add(
            b.or(
                b.like(b.lower(r.get("trxId")), "%" + query + "%"),
                r.get("fromAccountId").in(ids),
                r.get("toAccountId").in(ids),
                b.like(b.lower(r.get("reference")), "%" + query + "%")));
      }
      LocalDate from = null, to = null;
      String preset = f.getOrDefault("period", "");
      if (Set.of("today", "7", "30").contains(preset))
        from =
            LocalDate.now(Display.DHAKA)
                .minusDays("today".equals(preset) ? 0 : Integer.parseInt(preset) - 1);
      if (!f.getOrDefault("from", "").isBlank()) from = LocalDate.parse(f.get("from"));
      if (!f.getOrDefault("to", "").isBlank()) to = LocalDate.parse(f.get("to"));
      if (from != null)
        p.add(
            b.greaterThanOrEqualTo(
                r.get("createdAt"), from.atStartOfDay(Display.DHAKA).toInstant()));
      if (to != null)
        p.add(
            b.lessThan(r.get("createdAt"), to.plusDays(1).atStartOfDay(Display.DHAKA).toInstant()));
      if (!f.getOrDefault("min", "").isBlank())
        p.add(b.greaterThanOrEqualTo(r.get("amount"), new BigDecimal(f.get("min"))));
      if (!f.getOrDefault("max", "").isBlank())
        p.add(b.lessThanOrEqualTo(r.get("amount"), new BigDecimal(f.get("max"))));
      return b.and(p.toArray(Predicate[]::new));
    };
  }

  private int integer(String value, int min, int max) {
    try {
      return Math.min(max, Math.max(min, Integer.parseInt(value)));
    } catch (Exception e) {
      return min;
    }
  }

  public String csv(List<PaymentTransaction> items) {
    StringBuilder s = new StringBuilder("TrxID,Date,Type,Status,Amount,Fee,Reference\r\n");
    for (var t : items)
      s.append(
              String.join(
                  ",",
                  List.of(
                          t.getTrxId(),
                          new Display().date(t.getCreatedAt()),
                          t.getType().getLabel(),
                          t.getStatus(),
                          t.getAmount().toString(),
                          t.getFee().toString(),
                          t.getReference() == null ? "" : t.getReference())
                      .stream()
                      .map(HistoryService::csvCell)
                      .toList()))
          .append("\r\n");
    return s.toString();
  }

  public static String csvCell(String value) {
    String safe = value.matches("^[=+@\\-\\t\\r].*") ? "'" + value : value;
    return "\"" + safe.replace("\"", "\"\"") + "\"";
  }

  public BigDecimal balanceAt(UUID account, Instant before) {
    return ledger.findByAccountIdOrderByCreatedAtAsc(account).stream()
        .filter(e -> e.getCreatedAt().isBefore(before))
        .map(e -> e.getDirection().equals("CREDIT") ? e.getAmount() : e.getAmount().negate())
        .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
  }
}
