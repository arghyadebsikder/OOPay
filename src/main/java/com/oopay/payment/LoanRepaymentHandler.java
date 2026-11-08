package com.oopay.payment;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.*;
import java.math.*;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public class LoanRepaymentHandler extends AbstractTransactionHandler {
  private final LoanRepository loans;
  private final LoanInstallmentRepository installments;
  private final AccountRepository accounts;
  private final AuditService audit;

  public LoanRepaymentHandler(
      PaymentEngine engine,
      LoanRepository loans,
      LoanInstallmentRepository installments,
      AccountRepository accounts,
      AuditService audit) {
    super(engine);
    this.loans = loans;
    this.installments = installments;
    this.accounts = accounts;
    this.audit = audit;
  }

  public TransactionType type() {
    return TransactionType.LOAN_REPAYMENT;
  }

  protected void validate(TransactionRequest r) {
    Loan loan = loans.lockById(UUID.fromString(r.details().get("loanId"))).orElseThrow();
    if (!loan.getUserId().equals(r.userId())
        || !"ACTIVE".equals(loan.getStatus())
        || !r.userId().equals(accounts.findById(r.fromAccountId()).orElseThrow().getUserId())
        || !"Loan pool".equals(accounts.findById(r.toAccountId()).orElseThrow().getName()))
      throw new PaymentException("This loan cannot be paid from your wallet.");
    BigDecimal due;
    if ("true".equals(r.details().get("early")))
      due =
          loan.getOutstanding()
              .add(
                  installments.findByLoanIdOrderByNumber(loan.getId()).stream()
                      .filter(i -> !"PAID".equals(i.getStatus()))
                      .map(LoanInstallment::getLateFee)
                      .reduce(BigDecimal.ZERO, BigDecimal::add));
    else {
      var i =
          installments.findById(UUID.fromString(r.details().get("installmentId"))).orElseThrow();
      if (!i.getLoanId().equals(loan.getId()) || "PAID".equals(i.getStatus()))
        throw new PaymentException("This installment has already been paid.");
      due = i.getAmount().add(i.getLateFee());
    }
    if (due.compareTo(r.amount()) != 0)
      throw new PaymentException("The amount due has changed. Review the loan again.");
  }

  protected void afterPayment(TransactionRequest r, PaymentTransaction t) {
    Loan loan = loans.findById(UUID.fromString(r.details().get("loanId"))).orElseThrow();
    if ("true".equals(r.details().get("early"))) {
      for (var i : installments.findByLoanIdOrderByNumber(loan.getId()))
        if (!"PAID".equals(i.getStatus())) {
          i.setStatus("PAID");
          i.setPaidTrxId(t.getId());
        }
      loan.setOutstanding(BigDecimal.ZERO.setScale(2));
    } else {
      var i =
          installments.findById(UUID.fromString(r.details().get("installmentId"))).orElseThrow();
      i.setStatus("PAID");
      i.setPaidTrxId(t.getId());
      loan.setOutstanding(
          loan.getOutstanding().subtract(i.getPrincipalPart()).max(BigDecimal.ZERO));
    }
    if (loan.getOutstanding().signum() == 0) loan.setStatus("CLOSED");
    audit.log(
        "LOAN",
        loan.getStatus().equals("CLOSED") ? "LOAN_CLOSED" : "INSTALLMENT_PAID",
        "Loan",
        loan.getId().toString(),
        "SUCCESS",
        Map.of("transaction", t.getTrxId()));
  }
}
