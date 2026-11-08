package com.oopay.service;

import com.oopay.domain.*;
import com.oopay.repository.*;
import com.oopay.util.Display;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {
  private final PaymentTransactionRepository transactions;
  private final UserRepository users;
  private final LoanRepository loans;

  public DashboardService(
      PaymentTransactionRepository transactions, UserRepository users, LoanRepository loans) {
    this.transactions = transactions;
    this.users = users;
    this.loans = loans;
  }

  public Map<String, Object> stats(UUID account) {
    var all =
        account == null
            ? transactions.findAll()
            : transactions.findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(account, account);
    var success = all.stream().filter(t -> "SUCCESS".equals(t.getStatus())).toList();
    var today = LocalDate.now(Display.DHAKA);
    var month = today.withDayOfMonth(1).atStartOfDay(Display.DHAKA).toInstant();
    var start = today.atStartOfDay(Display.DHAKA).toInstant();
    BigDecimal in = BigDecimal.ZERO,
        out = BigDecimal.ZERO,
        fees = BigDecimal.ZERO,
        day = BigDecimal.ZERO;
    Map<String, BigDecimal> categories = new LinkedHashMap<>();
    List<String> labels = new ArrayList<>();
    List<BigDecimal> daily = new ArrayList<>();
    for (var t : success) {
      boolean incoming = account != null && account.equals(t.getToAccountId());
      if (!t.getCreatedAt().isBefore(month)) {
        if (incoming) in = in.add(t.getAmount());
        else {
          out = out.add(t.getAmount().add(t.getFee()));
          categories.merge(t.getType().getLabel(), t.getAmount(), BigDecimal::add);
        }
      }
      fees = fees.add(t.getFee());
      if (!t.getCreatedAt().isBefore(start) && !incoming) day = day.add(t.getAmount());
    }
    for (int i = 6; i >= 0; i--) {
      LocalDate date = today.minusDays(i);
      labels.add(date.getDayOfWeek().toString().substring(0, 3));
      daily.add(
          success.stream()
              .filter(t -> t.getCreatedAt().atZone(Display.DHAKA).toLocalDate().equals(date))
              .map(PaymentTransaction::getAmount)
              .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
    Map<String, Object> result = new LinkedHashMap<>();
    result.put("incoming", in);
    result.put("outgoing", out);
    result.put("fees", fees);
    result.put("dailySpent", day);
    result.put("labels", labels);
    result.put("daily", daily);
    result.put("categories", categories);
    result.put("users", users.count());
    result.put(
        "activeToday",
        users.findAll().stream()
            .filter(u -> u.getLastLoginAt() != null && !u.getLastLoginAt().isBefore(start))
            .count());
    result.put(
        "transactionsToday", all.stream().filter(t -> !t.getCreatedAt().isBefore(start)).count());
    result.put(
        "volumeToday",
        success.stream()
            .filter(t -> !t.getCreatedAt().isBefore(start))
            .map(PaymentTransaction::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add));
    result.put(
        "pendingLoans",
        loans.findAll().stream().filter(l -> "APPLIED".equals(l.getStatus())).count());
    result.put("failed", all.stream().filter(t -> "FAILED".equals(t.getStatus())).count());
    return result;
  }
}
