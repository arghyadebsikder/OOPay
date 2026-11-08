package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "charge_rules")
public class ChargeRule extends BaseEntity {
  @Enumerated(EnumType.STRING)
  private TransactionType trxType;

  public TransactionType getTrxType() {
    return trxType;
  }

  public void setTrxType(TransactionType value) {
    this.trxType = value;
  }

  private String feeKind;

  public String getFeeKind() {
    return feeKind;
  }

  public void setFeeKind(String value) {
    this.feeKind = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal flatAmount;

  public BigDecimal getFlatAmount() {
    return flatAmount;
  }

  public void setFlatAmount(BigDecimal value) {
    this.flatAmount = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal percent;

  public BigDecimal getPercent() {
    return percent;
  }

  public void setPercent(BigDecimal value) {
    this.percent = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal minFee;

  public BigDecimal getMinFee() {
    return minFee;
  }

  public void setMinFee(BigDecimal value) {
    this.minFee = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal maxFee;

  public BigDecimal getMaxFee() {
    return maxFee;
  }

  public void setMaxFee(BigDecimal value) {
    this.maxFee = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal minAmount;

  public BigDecimal getMinAmount() {
    return minAmount;
  }

  public void setMinAmount(BigDecimal value) {
    this.minAmount = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal maxAmount;

  public BigDecimal getMaxAmount() {
    return maxAmount;
  }

  public void setMaxAmount(BigDecimal value) {
    this.maxAmount = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal dailyLimit;

  public BigDecimal getDailyLimit() {
    return dailyLimit;
  }

  public void setDailyLimit(BigDecimal value) {
    this.dailyLimit = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal monthlyLimit;

  public BigDecimal getMonthlyLimit() {
    return monthlyLimit;
  }

  public void setMonthlyLimit(BigDecimal value) {
    this.monthlyLimit = value;
  }
}
