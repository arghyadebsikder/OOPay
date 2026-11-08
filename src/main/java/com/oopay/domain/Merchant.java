package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "merchants")
public class Merchant extends BaseEntity {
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

  private String merchantCode;

  public String getMerchantCode() {
    return merchantCode;
  }

  public void setMerchantCode(String value) {
    this.merchantCode = value;
  }

  private String city;

  public String getCity() {
    return city;
  }

  public void setCity(String value) {
    this.city = value;
  }

  private String mcc;

  public String getMcc() {
    return mcc;
  }

  public void setMcc(String value) {
    this.mcc = value;
  }

  private UUID accountId;

  public UUID getAccountId() {
    return accountId;
  }

  public void setAccountId(UUID value) {
    this.accountId = value;
  }

  @Column(length = 2048)
  private String qrPayload;

  public String getQrPayload() {
    return qrPayload;
  }

  public void setQrPayload(String value) {
    this.qrPayload = value;
  }

  private boolean active;

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean value) {
    this.active = value;
  }
}
