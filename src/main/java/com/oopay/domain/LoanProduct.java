package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "loan_products")
public class LoanProduct extends BaseEntity {
  private String name;

  public String getName() {
    return name;
  }

  public void setName(String value) {
    this.name = value;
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
  private BigDecimal annualRate;

  public BigDecimal getAnnualRate() {
    return annualRate;
  }

  public void setAnnualRate(BigDecimal value) {
    this.annualRate = value;
  }

  private String tenures;

  public String getTenures() {
    return tenures;
  }

  public void setTenures(String value) {
    this.tenures = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal processingFeePercent;

  public BigDecimal getProcessingFeePercent() {
    return processingFeePercent;
  }

  public void setProcessingFeePercent(BigDecimal value) {
    this.processingFeePercent = value;
  }

  private boolean active;

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean value) {
    this.active = value;
  }
}
