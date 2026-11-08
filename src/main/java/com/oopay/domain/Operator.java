package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "operators")
public class Operator extends BaseEntity {
  private String name;

  public String getName() {
    return name;
  }

  public void setName(String value) {
    this.name = value;
  }

  private String code;

  public String getCode() {
    return code;
  }

  public void setCode(String value) {
    this.code = value;
  }

  private String prefixes;

  public String getPrefixes() {
    return prefixes;
  }

  public void setPrefixes(String value) {
    this.prefixes = value;
  }

  private UUID accountId;

  public UUID getAccountId() {
    return accountId;
  }

  public void setAccountId(UUID value) {
    this.accountId = value;
  }
}
