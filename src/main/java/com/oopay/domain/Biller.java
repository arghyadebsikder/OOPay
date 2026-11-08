package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "billers")
public class Biller extends BaseEntity {
  private String name;

  public String getName() {
    return name;
  }

  public void setName(String value) {
    this.name = value;
  }

  private String category;

  public String getCategory() {
    return category;
  }

  public void setCategory(String value) {
    this.category = value;
  }

  private String inputLabel;

  public String getInputLabel() {
    return inputLabel;
  }

  public void setInputLabel(String value) {
    this.inputLabel = value;
  }

  private UUID accountId;

  public UUID getAccountId() {
    return accountId;
  }

  public void setAccountId(UUID value) {
    this.accountId = value;
  }

  private boolean active;

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean value) {
    this.active = value;
  }
}
