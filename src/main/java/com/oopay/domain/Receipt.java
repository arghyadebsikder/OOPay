package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "receipts")
public class Receipt extends BaseEntity {
  private String receiptNo;

  public String getReceiptNo() {
    return receiptNo;
  }

  public void setReceiptNo(String value) {
    this.receiptNo = value;
  }

  private UUID transactionId;

  public UUID getTransactionId() {
    return transactionId;
  }

  public void setTransactionId(UUID value) {
    this.transactionId = value;
  }

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private Map<String, String> snapshot = new LinkedHashMap<>();

  public Map<String, String> getSnapshot() {
    return snapshot;
  }

  public void setSnapshot(Map<String, String> value) {
    this.snapshot = value;
  }
}
