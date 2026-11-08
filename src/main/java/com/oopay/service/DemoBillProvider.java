package com.oopay.service;

import com.oopay.exception.PaymentException;
import com.oopay.util.Display;
import java.math.*;
import java.time.*;
import org.springframework.stereotype.Service;

@Service
public class DemoBillProvider implements BillProvider {
  public Bill fetch(String customerNo, String month) {
    if (customerNo == null || !customerNo.matches("[A-Za-z0-9-]{4,24}"))
      throw new PaymentException("Enter a customer number of 4 to 24 letters or digits.");
    YearMonth period;
    try {
      period = YearMonth.parse(month);
    } catch (Exception e) {
      throw new PaymentException("Choose a valid bill month.");
    }
    if (period.isAfter(YearMonth.now(Display.DHAKA)))
      throw new PaymentException("Choose this month or an earlier month.");
    BigDecimal amount =
        BigDecimal.valueOf(300 + Math.floorMod((customerNo + month).hashCode(), 1900)).setScale(2);
    LocalDate due = period.atEndOfMonth();
    BigDecimal late =
        due.isBefore(LocalDate.now(Display.DHAKA))
            ? amount.multiply(new BigDecimal("0.02")).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO.setScale(2);
    return new Bill(
        "Demo Customer " + customerNo.substring(customerNo.length() - 3),
        customerNo,
        month,
        amount,
        late,
        due);
  }
}
