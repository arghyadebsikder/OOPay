package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "audit_logs")
public class AuditLog extends BaseEntity {
  private UUID actorUserId;

  public UUID getActorUserId() {
    return actorUserId;
  }

  public void setActorUserId(UUID value) {
    this.actorUserId = value;
  }

  private String actorRole;

  public String getActorRole() {
    return actorRole;
  }

  public void setActorRole(String value) {
    this.actorRole = value;
  }

  private String category;

  public String getCategory() {
    return category;
  }

  public void setCategory(String value) {
    this.category = value;
  }

  private String action;

  public String getAction() {
    return action;
  }

  public void setAction(String value) {
    this.action = value;
  }

  private String entityType;

  public String getEntityType() {
    return entityType;
  }

  public void setEntityType(String value) {
    this.entityType = value;
  }

  private String entityId;

  public String getEntityId() {
    return entityId;
  }

  public void setEntityId(String value) {
    this.entityId = value;
  }

  private String result;

  public String getResult() {
    return result;
  }

  public void setResult(String value) {
    this.result = value;
  }

  private String ip;

  public String getIp() {
    return ip;
  }

  public void setIp(String value) {
    this.ip = value;
  }

  @Column(length = 2048)
  private String userAgent;

  public String getUserAgent() {
    return userAgent;
  }

  public void setUserAgent(String value) {
    this.userAgent = value;
  }

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private Map<String, String> details = new LinkedHashMap<>();

  public Map<String, String> getDetails() {
    return details;
  }

  public void setDetails(Map<String, String> value) {
    this.details = value;
  }
}
