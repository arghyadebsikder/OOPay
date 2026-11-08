package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry extends BaseEntity {
  private UUID transactionId;

  public UUID getTransactionId() {
    return transactionId;
  }

  public void setTransactionId(UUID value) {
    this.transactionId = value;
  }

  private UUID accountId;

  public UUID getAccountId() {
    return accountId;
  }

  public void setAccountId(UUID value) {
    this.accountId = value;
  }

  private String direction;

  public String getDirection() {
    return direction;
  }

  public void setDirection(String value) {
    this.direction = value;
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
  private BigDecimal balanceAfter;

  public BigDecimal getBalanceAfter() {
    return balanceAfter;
  }

  public void setBalanceAfter(BigDecimal value) {
    this.balanceAfter = value;
  }
}
