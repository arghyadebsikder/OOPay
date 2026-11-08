package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "loans")
public class Loan extends BaseEntity {
  private UUID userId;

  public UUID getUserId() {
    return userId;
  }

  public void setUserId(UUID value) {
    this.userId = value;
  }

  private UUID productId;

  public UUID getProductId() {
    return productId;
  }

  public void setProductId(UUID value) {
    this.productId = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal principal;

  public BigDecimal getPrincipal() {
    return principal;
  }

  public void setPrincipal(BigDecimal value) {
    this.principal = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal annualRate;

  public BigDecimal getAnnualRate() {
    return annualRate;
  }

  public void setAnnualRate(BigDecimal value) {
    this.annualRate = value;
  }

  private int tenureMonths;

  public int getTenureMonths() {
    return tenureMonths;
  }

  public void setTenureMonths(int value) {
    this.tenureMonths = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal emi;

  public BigDecimal getEmi() {
    return emi;
  }

  public void setEmi(BigDecimal value) {
    this.emi = value;
  }

  @Column(length = 2048)
  private String purpose;

  public String getPurpose() {
    return purpose;
  }

  public void setPurpose(String value) {
    this.purpose = value;
  }

  private String status;

  public String getStatus() {
    return status;
  }

  public void setStatus(String value) {
    this.status = value;
  }

  private UUID decidedBy;

  public UUID getDecidedBy() {
    return decidedBy;
  }

  public void setDecidedBy(UUID value) {
    this.decidedBy = value;
  }

  private Instant decidedAt;

  public Instant getDecidedAt() {
    return decidedAt;
  }

  public void setDecidedAt(Instant value) {
    this.decidedAt = value;
  }

  @Column(length = 2048)
  private String remark;

  public String getRemark() {
    return remark;
  }

  public void setRemark(String value) {
    this.remark = value;
  }

  private UUID disbursedTrxId;

  public UUID getDisbursedTrxId() {
    return disbursedTrxId;
  }

  public void setDisbursedTrxId(UUID value) {
    this.disbursedTrxId = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal outstanding;

  public BigDecimal getOutstanding() {
    return outstanding;
  }

  public void setOutstanding(BigDecimal value) {
    this.outstanding = value;
  }
}
