package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "institutions")
public class Institution extends BaseEntity {
  private String name;

  public String getName() {
    return name;
  }

  public void setName(String value) {
    this.name = value;
  }

  private String kind;

  public String getKind() {
    return kind;
  }

  public void setKind(String value) {
    this.kind = value;
  }

  private String city;

  public String getCity() {
    return city;
  }

  public void setCity(String value) {
    this.city = value;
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
