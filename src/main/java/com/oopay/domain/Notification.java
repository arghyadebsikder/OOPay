package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {
  private UUID userId;

  public UUID getUserId() {
    return userId;
  }

  public void setUserId(UUID value) {
    this.userId = value;
  }

  private String title;

  public String getTitle() {
    return title;
  }

  public void setTitle(String value) {
    this.title = value;
  }

  @Column(length = 2048)
  private String message;

  public String getMessage() {
    return message;
  }

  public void setMessage(String value) {
    this.message = value;
  }

  @Column(name = "is_read")
  private boolean read;

  public boolean isRead() {
    return read;
  }

  public void setRead(boolean value) {
    this.read = value;
  }
}
