package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "contacts")
public class Contact extends BaseEntity {
  private UUID userId;

  public UUID getUserId() {
    return userId;
  }

  public void setUserId(UUID value) {
    this.userId = value;
  }

  private String name;

  public String getName() {
    return name;
  }

  public void setName(String value) {
    this.name = value;
  }

  private String mobile;

  public String getMobile() {
    return mobile;
  }

  public void setMobile(String value) {
    this.mobile = value;
  }

  private String accountNo;

  public String getAccountNo() {
    return accountNo;
  }

  public void setAccountNo(String value) {
    this.accountNo = value;
  }

  private String kind;

  public String getKind() {
    return kind;
  }

  public void setKind(String value) {
    this.kind = value;
  }

  private String nickname;

  public String getNickname() {
    return nickname;
  }

  public void setNickname(String value) {
    this.nickname = value;
  }
}
