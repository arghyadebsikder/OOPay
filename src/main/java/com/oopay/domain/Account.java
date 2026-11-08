package com.oopay.domain;

import com.oopay.exception.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account extends BaseEntity {
  private UUID userId;
  private String accountNo, type, name, status;

  @Column(precision = 14, scale = 2, nullable = false)
  private BigDecimal balance = BigDecimal.ZERO.setScale(2);

  @Version private long version;

  protected Account() {}

  public Account(UUID userId, String accountNo, String type, String name) {
    this.userId = userId;
    this.accountNo = new AccountNumber(accountNo).value();
    this.type = type;
    this.name = name;
    this.status = "ACTIVE";
  }

  public void debit(BigDecimal amount) {
    validate(amount);
    if (!"SYSTEM".equals(type) && balance.compareTo(amount) < 0)
      throw new InsufficientBalanceException();
    balance = balance.subtract(amount);
  }

  public void credit(BigDecimal amount) {
    validate(amount);
    balance = balance.add(amount);
  }

  private void validate(BigDecimal amount) {
    if (!"ACTIVE".equals(status)) throw new AccountBlockedException();
    if (amount == null || amount.signum() <= 0 || amount.scale() > 2)
      throw new PaymentException("Enter a positive amount with at most two decimals.");
  }

  public UUID getUserId() {
    return userId;
  }

  public String getAccountNo() {
    return accountNo;
  }

  public String getType() {
    return type;
  }

  public String getName() {
    return name;
  }

  public String getStatus() {
    return status;
  }

  public BigDecimal getBalance() {
    return balance;
  }

  public long getVersion() {
    return version;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public void setName(String name) {
    this.name = name;
  }
}
