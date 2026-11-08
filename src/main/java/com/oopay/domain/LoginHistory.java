package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "login_history")
public class LoginHistory extends BaseEntity {
  private UUID userId;

  public UUID getUserId() {
    return userId;
  }

  public void setUserId(UUID value) {
    this.userId = value;
  }

  private String mobileTried;

  public String getMobileTried() {
    return mobileTried;
  }

  public void setMobileTried(String value) {
    this.mobileTried = value;
  }

  private String ip;

  public String getIp() {
    return ip;
  }

  public void setIp(String value) {
    this.ip = value;
  }

  @Column(length = 2048)
  private String device;

  public String getDevice() {
    return device;
  }

  public void setDevice(String value) {
    this.device = value;
  }

  private boolean success;

  public boolean isSuccess() {
    return success;
  }

  public void setSuccess(boolean value) {
    this.success = value;
  }
}
