package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.*;
import org.springframework.stereotype.Component;

@Component
public class PartnerPaymentValidator {
  private final AccountRepository accounts;
  private final CatalogRepository catalog;

  public PartnerPaymentValidator(AccountRepository accounts, CatalogRepository catalog) {
    this.accounts = accounts;
    this.catalog = catalog;
  }

  public void validate(TransactionRequest r, String accountType) {
    var from = accounts.findById(r.fromAccountId()).orElseThrow();
    var to = accounts.findById(r.toAccountId()).orElseThrow();
    if (!r.userId().equals(from.getUserId()) || !accountType.equals(to.getType()))
      throw new PaymentException("The payment account is invalid.");
    boolean active =
        switch (accountType) {
          case "MERCHANT" ->
              catalog.all(Merchant.class).stream()
                  .anyMatch(x -> x.getAccountId().equals(to.getId()) && x.isActive());
          case "BILLER" ->
              catalog.all(Biller.class).stream()
                  .anyMatch(x -> x.getAccountId().equals(to.getId()) && x.isActive());
          case "INSTITUTION" ->
              catalog.all(Institution.class).stream()
                  .anyMatch(x -> x.getAccountId().equals(to.getId()) && x.isActive());
          default -> true;
        };
    if (!active) throw new PaymentException("This payment partner is no longer active.");
  }

  public void record(TransactionRequest r, PaymentTransaction t) {
    var d = r.details();
    if (r.type() == TransactionType.BILL_PAY) {
      BillPayment b = new BillPayment();
      b.setTransactionId(t.getId());
      b.setBillerId(java.util.UUID.fromString(d.get("billerId")));
      b.setCustomerNo(d.get("Customer number"));
      b.setBillMonth(d.get("Bill month"));
      b.setBillAmount(new java.math.BigDecimal(d.get("Bill amount")));
      b.setLateFee(new java.math.BigDecimal(d.get("Late fee")));
      catalog.save(b);
    }
    if (r.type() == TransactionType.EDU_PAY) {
      EducationPayment e = new EducationPayment();
      e.setTransactionId(t.getId());
      e.setInstitutionId(java.util.UUID.fromString(d.get("institutionId")));
      e.setStudentName(d.get("Student name"));
      e.setStudentId(d.get("Student ID"));
      e.setClassOrProgram(d.get("Class / program"));
      e.setTerm(d.get("Term"));
      e.setFeeType(d.get("Fee type"));
      catalog.save(e);
    }
  }
}
