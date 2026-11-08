package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "fee_types")
public class FeeType extends BaseEntity {
  private UUID institutionId;

  public UUID getInstitutionId() {
    return institutionId;
  }

  public void setInstitutionId(UUID value) {
    this.institutionId = value;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String value) {
    this.name = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal defaultAmount;

  public BigDecimal getDefaultAmount() {
    return defaultAmount;
  }

  public void setDefaultAmount(BigDecimal value) {
    this.defaultAmount = value;
  }
}
