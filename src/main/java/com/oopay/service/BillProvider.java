package com.oopay.service;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface BillProvider {
  record Bill(
      String customerName,
      String customerNo,
      String month,
      BigDecimal amount,
      BigDecimal lateFee,
      LocalDate dueDate) {
    public BigDecimal total() {
      return amount.add(lateFee);
    }
  }

  Bill fetch(String customerNo, String month);
}
