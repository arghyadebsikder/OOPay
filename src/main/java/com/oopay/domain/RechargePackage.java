package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "recharge_packages")
public class RechargePackage extends BaseEntity {
  private UUID operatorId;

  public UUID getOperatorId() {
    return operatorId;
  }

  public void setOperatorId(UUID value) {
    this.operatorId = value;
  }

  private String kind;

  public String getKind() {
    return kind;
  }

  public void setKind(String value) {
    this.kind = value;
  }

  private String label;

  public String getLabel() {
    return label;
  }

  public void setLabel(String value) {
    this.label = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal price;

  public BigDecimal getPrice() {
    return price;
  }

  public void setPrice(BigDecimal value) {
    this.price = value;
  }

  private int validityDays;

  public int getValidityDays() {
    return validityDays;
  }

  public void setValidityDays(int value) {
    this.validityDays = value;
  }
}
