package com.oopay.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "transactions")
public class PaymentTransaction extends BaseEntity {
  private String trxId;

  public String getTrxId() {
    return trxId;
  }

  public void setTrxId(String value) {
    this.trxId = value;
  }

  @Enumerated(EnumType.STRING)
  private TransactionType type;

  public TransactionType getType() {
    return type;
  }

  public void setType(TransactionType value) {
    this.type = value;
  }

  private String status;

  public String getStatus() {
    return status;
  }

  public void setStatus(String value) {
    this.status = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal amount;

  public BigDecimal getAmount() {
    return amount;
  }

  public void setAmount(BigDecimal value) {
    this.amount = value;
  }

  @Column(precision = 14, scale = 2)
  private BigDecimal fee;

  public BigDecimal getFee() {
    return fee;
  }

  public void setFee(BigDecimal value) {
    this.fee = value;
  }

  private UUID fromAccountId;

  public UUID getFromAccountId() {
    return fromAccountId;
  }

  public void setFromAccountId(UUID value) {
    this.fromAccountId = value;
  }

  private UUID toAccountId;

  public UUID getToAccountId() {
    return toAccountId;
  }

  public void setToAccountId(UUID value) {
    this.toAccountId = value;
  }

  private UUID actorUserId;

  public UUID getActorUserId() {
    return actorUserId;
  }

  public void setActorUserId(UUID value) {
    this.actorUserId = value;
  }

  @Column(length = 2048)
  private String note;

  public String getNote() {
    return note;
  }

  public void setNote(String value) {
    this.note = value;
  }

  @Column(length = 2048)
  private String reference;

  public String getReference() {
    return reference;
  }

  public void setReference(String value) {
    this.reference = value;
  }

  private String channel;

  public String getChannel() {
    return channel;
  }

  public void setChannel(String value) {
    this.channel = value;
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

  private String idempotencyKey;

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public void setIdempotencyKey(String value) {
    this.idempotencyKey = value;
  }

  private UUID reversalOf;

  public UUID getReversalOf() {
    return reversalOf;
  }

  public void setReversalOf(UUID value) {
    this.reversalOf = value;
  }
}
