package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "loan_installments")
public class LoanInstallment extends BaseEntity {
  private UUID loanId;

  public UUID getLoanId() {
    return loanId;
  }

  public void setLoanId(UUID value) {
    this.loanId = value;
  }

  @Column(name = "installment_no")
  private int number;

  public int getNumber() {
    return number;
  }

  public void setNumber(int value) {
    this.number = value;
  }

  private LocalDate dueDate;

  public LocalDate getDueDate() {
    return dueDate;
  }

  public void setDueDate(LocalDate value) {
    this.dueDate = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal amount;

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal value) {
    this.amount = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal principalPart;

  public BigDecimal getPrincipalPart() {
    return principalPart;
  }

  public void setPrincipalPart(BigDecimal value) {
    this.principalPart = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal interestPart;

  public BigDecimal getInterestPart() {
    return interestPart;
  }

  public void setInterestPart(BigDecimal value) {
    this.interestPart = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal lateFee;

  public BigDecimal getLateFee() {
    return lateFee;
  }

  public void setLateFee(BigDecimal value) {
    this.lateFee = value;
  }

  private String status;

  public String getStatus() {
    return status;
  }

  public void setStatus(String value) {
    this.status = value;
  }

  private UUID paidTrxId;

  public UUID getPaidTrxId() {
    return paidTrxId;
  }

  public void setPaidTrxId(UUID value) {
    this.paidTrxId = value;
  }
}
