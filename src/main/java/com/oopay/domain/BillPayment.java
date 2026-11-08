package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "bill_payments")
public class BillPayment extends BaseEntity {
  private UUID transactionId;

  public UUID getTransactionId() {
    return transactionId;
  }

  public void setTransactionId(UUID value) {
    this.transactionId = value;
  }

  private UUID billerId;

  public UUID getBillerId() {
    return billerId;
  }

  public void setBillerId(UUID value) {
    this.billerId = value;
  }

  private String customerNo;

  public String getCustomerNo() {
    return customerNo;
  }

  public void setCustomerNo(String value) {
    this.customerNo = value;
  }

  private String billMonth;

  public String getBillMonth() {
    return billMonth;
  }

  public void setBillMonth(String value) {
    this.billMonth = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal billAmount;

  public BigDecimal getBillAmount() {
    return billAmount;
  }

  public void setBillAmount(BigDecimal value) {
    this.billAmount = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal lateFee;

  public BigDecimal getLateFee() {
    return lateFee;
  }

  public void setLateFee(BigDecimal value) {
    this.lateFee = value;
  }
}
