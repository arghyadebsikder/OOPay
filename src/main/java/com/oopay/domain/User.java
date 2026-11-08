package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "users")
public class User extends BaseEntity {
  private String googleSubject;
  public String getGoogleSubject() { return googleSubject; }
  public void setGoogleSubject(String value) { googleSubject = value; }
  private String fullName;

  public String getFullName() {
    return fullName;
  }

  public void setFullName(String value) {
    this.fullName = value;
  }

  private String mobile;

  public String getMobile() {
    return mobile;
  }

  public void setMobile(String value) {
    this.mobile = value;
  }

  private String email;

  public String getEmail() {
    return email;
  }

  public void setEmail(String value) {
    this.email = value;
  }

  private String passwordHash;

  public String getPasswordHash() {
    return passwordHash;
  }

  public void setPasswordHash(String value) {
    this.passwordHash = value;
  }

  private String pinHash;

  public String getPinHash() {
    return pinHash;
  }

  public void setPinHash(String value) {
    this.pinHash = value;
  }

  private String role;

  public String getRole() {
    return role;
  }

  public void setRole(String value) {
    this.role = value;
  }

  private String status;

  public String getStatus() {
    return status;
  }

  public void setStatus(String value) {
    this.status = value;
  }

  private int failedLogins;

  public int getFailedLogins() {
    return failedLogins;
  }

  public void setFailedLogins(int value) {
    this.failedLogins = value;
  }

  private Instant lockedUntil;

  public Instant getLockedUntil() {
    return lockedUntil;
  }

  public void setLockedUntil(Instant value) {
    this.lockedUntil = value;
  }

  private int failedPins;

  public int getFailedPins() {
    return failedPins;
  }

  public void setFailedPins(int value) {
    this.failedPins = value;
  }

  private Instant pinLockedUntil;

  public Instant getPinLockedUntil() {
    return pinLockedUntil;
  }

  public void setPinLockedUntil(Instant value) {
    this.pinLockedUntil = value;
  }

  private Instant lastLoginAt;

  public Instant getLastLoginAt() {
    return lastLoginAt;
  }

  public void setLastLoginAt(Instant value) {
    this.lastLoginAt = value;
  }
}
