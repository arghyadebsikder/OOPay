package com.oopay.service;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.payment.*;
import com.oopay.repository.*;
import com.oopay.util.Display;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanService {
  private final LoanRepository loans;
  private final LoanInstallmentRepository installments;
  private final LoanProductRepository products;
  private final UserRepository users;
  private final PaymentTransactionRepository transactions;
  private final AccountService accounts;
  private final HandlerRegistry handlers;
  private final LoanCalculator calculator;
  private final AuditService audit;
  private final NotificationRepository notifications;

  public LoanService(
      LoanRepository loans,
      LoanInstallmentRepository installments,
      LoanProductRepository products,
      UserRepository users,
      PaymentTransactionRepository transactions,
      AccountService accounts,
      HandlerRegistry handlers,
      LoanCalculator calculator,
      AuditService audit,
      NotificationRepository notifications) {
    this.loans = loans;
    this.installments = installments;
    this.products = products;
    this.users = users;
    this.transactions = transactions;
    this.accounts = accounts;
    this.handlers = handlers;
    this.calculator = calculator;
    this.audit = audit;
    this.notifications = notifications;
  }

  public List<LoanProduct> products() {
    return products.findAll().stream().filter(LoanProduct::isActive).toList();
  }

  public List<Loan> mine(UUID user) {
    return loans.findByUserIdOrderByCreatedAtDesc(user);
  }

  public List<Loan> all() {
    return loans.findAll();
  }

  public Loan get(UUID id) {
    return loans.findById(id).orElseThrow(() -> new PaymentException("Loan not found."));
  }

  public List<LoanInstallment> schedule(UUID id) {
    return installments.findByLoanIdOrderByNumber(id);
  }

  public LoanProduct product(UUID id) {
    return products.findById(id).orElseThrow(() -> new PaymentException("Select a loan product."));
  }

  public String eligibility(User user) {
    if (user.getCreatedAt().isAfter(Instant.now().minus(Duration.ofDays(7))))
      return "Your account becomes eligible after 7 days.";
    if (mine(user.getId()).stream()
        .anyMatch(l -> List.of("ACTIVE", "APPLIED", "APPROVED").contains(l.getStatus())))
      return "Finish your current loan or application before applying again.";
    var a = accounts.forUser(user.getId());
    if (transactions
            .findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(a.getId(), a.getId())
            .stream()
            .filter(t -> "SUCCESS".equals(t.getStatus()))
            .count()
        < 3) return "Make at least 3 successful transactions to become eligible.";
    return "You're eligible to apply for a demo loan.";
  }

  @Transactional
  public Loan apply(User user, UUID productId, BigDecimal amount, int months, String purpose) {
    users.lockById(user.getId()).orElseThrow();
    String eligible = eligibility(user);
    if (!eligible.startsWith("You're")) throw new PaymentException(eligible);
    LoanProduct p = product(productId);
    if (!p.isActive()
        || amount.scale() > 2
        || amount.compareTo(p.getMinAmount()) < 0
        || amount.compareTo(p.getMaxAmount()) > 0
        || !Arrays.asList(p.getTenures().split(",")).contains(String.valueOf(months)))
      throw new PaymentException("Choose an amount and tenure within the product limits.");
    if (purpose.isBlank() || purpose.length() > 300)
      throw new PaymentException("Tell us your loan purpose in 300 characters or fewer.");
    Loan l = new Loan();
    l.setUserId(user.getId());
    l.setProductId(p.getId());
    l.setPrincipal(amount);
    l.setAnnualRate(p.getAnnualRate());
    l.setTenureMonths(months);
    l.setEmi(calculator.emi(amount, p.getAnnualRate(), months));
    l.setPurpose(purpose);
    l.setStatus("APPLIED");
    l.setOutstanding(BigDecimal.ZERO);
    loans.save(l);
    audit.log(
        "LOAN",
        "LOAN_APPLIED",
        "Loan",
        l.getId().toString(),
        "SUCCESS",
        Map.of("amount", amount.toPlainString()));
    for (User admin : users.findByRole("ADMIN")) {
      Notification n = new Notification();
      n.setUserId(admin.getId());
      n.setTitle("New loan application");
      n.setMessage(user.getFullName() + " applied for BDT " + amount);
      notifications.save(n);
    }
    return l;
  }

  @Transactional
  public void decide(UUID id, User admin, boolean approve, String remark) {
    Loan l = loans.lockById(id).orElseThrow();
    if (!"APPLIED".equals(l.getStatus()))
      throw new PaymentException("This application has already been reviewed.");
    if (remark.isBlank() || remark.length() > 300)
      throw new PaymentException("Add a decision remark, up to 300 characters.");
    l.setDecidedBy(admin.getId());
    l.setDecidedAt(Instant.now());
    l.setRemark(remark);
    if (!approve) {
      l.setStatus("REJECTED");
    } else {
      var p = product(l.getProductId());
      var charge =
          l.getPrincipal()
              .multiply(p.getProcessingFeePercent())
              .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
      var trx =
          handlers
              .get(TransactionType.LOAN_DISBURSEMENT)
              .process(
                  new TransactionRequest(
                      TransactionType.LOAN_DISBURSEMENT,
                      l.getUserId(),
                      accounts.system("Loan pool").getId(),
                      accounts.forUser(l.getUserId()).getId(),
                      l.getPrincipal(),
                      "Loan approved",
                      l.getId().toString(),
                      "WEB",
                      Map.of("Loan", l.getId().toString(), "processingFee", charge.toPlainString()),
                      "loan-disburse-" + l.getId()));
      l.setDisbursedTrxId(trx.getId());
      l.setOutstanding(l.getPrincipal());
      l.setStatus("ACTIVE");
      for (var row :
          calculator.schedule(
              l.getPrincipal(),
              l.getAnnualRate(),
              l.getTenureMonths(),
              LocalDate.now(Display.DHAKA))) {
        LoanInstallment i = new LoanInstallment();
        i.setLoanId(l.getId());
        i.setNumber(row.number());
        i.setDueDate(row.dueDate());
        i.setAmount(row.amount());
        i.setPrincipalPart(row.principal());
        i.setInterestPart(row.interest());
        i.setLateFee(BigDecimal.ZERO);
        i.setStatus("DUE");
        installments.save(i);
      }
    }
    audit.log(
        "LOAN",
        approve ? "LOAN_APPROVED" : "LOAN_REJECTED",
        "Loan",
        id.toString(),
        "SUCCESS",
        Map.of("remark", remark));
  }

  public TransactionRequest repayment(User user, UUID loanId, UUID installmentId, boolean early) {
    Loan l = get(loanId);
    if (!l.getUserId().equals(user.getId()) || !"ACTIVE".equals(l.getStatus()))
      throw new PaymentException("This loan is not available for payment.");
    Map<String, String> d = new LinkedHashMap<>();
    d.put("loanId", l.getId().toString());
    d.put("Loan", l.getId().toString().substring(0, 8).toUpperCase());
    d.put("early", String.valueOf(early));
    BigDecimal amount;
    if (early) {
      amount =
          l.getOutstanding()
              .add(
                  schedule(l.getId()).stream()
                      .filter(i -> !"PAID".equals(i.getStatus()))
                      .map(LoanInstallment::getLateFee)
                      .reduce(BigDecimal.ZERO, BigDecimal::add));
      d.put("Payment", "Early settlement");
    } else {
      var i =
          schedule(l.getId()).stream()
              .filter(x -> x.getId().equals(installmentId) && !"PAID".equals(x.getStatus()))
              .findFirst()
              .orElseThrow(() -> new PaymentException("Choose an unpaid installment."));
      amount = i.getAmount().add(i.getLateFee());
      d.put("installmentId", i.getId().toString());
      d.put("Installment", String.valueOf(i.getNumber()));
    }
    return new TransactionRequest(
        TransactionType.LOAN_REPAYMENT,
        user.getId(),
        accounts.forUser(user.getId()).getId(),
        accounts.system("Loan pool").getId(),
        amount,
        "Loan repayment",
        "",
        "WEB",
        d,
        UUID.randomUUID().toString());
  }

  @Scheduled(cron = "0 5 0 * * *", zone = "Asia/Dhaka")
  @Transactional
  public void dailyJobs() {
    int count = 0;
    for (var candidate : loans.findAll()) {
      if (!"ACTIVE".equals(candidate.getStatus())) continue;
      loans.lockById(candidate.getId()).orElseThrow();
      for (var i : schedule(candidate.getId()))
        if ("DUE".equals(i.getStatus()) && i.getDueDate().isBefore(LocalDate.now(Display.DHAKA))) {
          i.setStatus("OVERDUE");
          i.setLateFee(
              i.getAmount().multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP));
          count++;
          audit.log(
              "LOAN",
              "LATE_FEE_ADDED",
              "LoanInstallment",
              i.getId().toString(),
              "SUCCESS",
              Map.of("lateFee", i.getLateFee().toPlainString()));
        }
    }
    audit.log(
        "SYSTEM",
        "DAILY_JOB_RUN",
        "Loan",
        null,
        "SUCCESS",
        Map.of("overdue", String.valueOf(count)));
  }
}
