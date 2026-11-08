package com.oopay;

import static org.assertj.core.api.Assertions.*;

import com.oopay.domain.*;
import com.oopay.exception.*;
import com.oopay.payment.*;
import com.oopay.qr.QrService;
import com.oopay.service.*;
import com.oopay.util.Ids;
import java.math.*;
import java.time.*;
import org.junit.jupiter.api.Test;

class MoneyAndRulesTest {
  @Test
  void moneyRejectsSubPaisaAndStaysExact() {
    assertThat(Money.of("0.10").plus(Money.of("0.20")).amount()).isEqualByComparingTo("0.30");
    assertThatThrownBy(() -> Money.of("1.001")).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void accountEncapsulatesBalanceAndRefusesOverdraft() {
    var a = new Account(null, "100000000099", "CUSTOMER", "Test");
    a.credit(new BigDecimal("100.00"));
    assertThatThrownBy(() -> a.debit(new BigDecimal("100.01")))
        .isInstanceOf(InsufficientBalanceException.class);
    assertThat(a.getBalance()).isEqualByComparingTo("100");
    a.setStatus("BLOCKED");
    assertThatThrownBy(() -> a.credit(BigDecimal.ONE)).isInstanceOf(AccountBlockedException.class);
  }

  @Test
  void feeStrategiesHandleBoundariesAndRounding() {
    assertThat(
            new SlabFee(new BigDecimal("1000"), new BigDecimal("5"))
                .calculate(new BigDecimal("1000")))
        .isEqualByComparingTo("0");
    assertThat(
            new SlabFee(new BigDecimal("1000"), new BigDecimal("5"))
                .calculate(new BigDecimal("1000.01")))
        .isEqualByComparingTo("5");
    assertThat(new FlatFee(new BigDecimal("5")).calculate(new BigDecimal("999")))
        .isEqualByComparingTo("5");
    var p = new PercentFee(new BigDecimal("1.5"), new BigDecimal("2"), new BigDecimal("50"));
    assertThat(p.calculate(new BigDecimal("10"))).isEqualByComparingTo("2");
    assertThat(p.calculate(new BigDecimal("5000"))).isEqualByComparingTo("50");
    assertThat(p.calculate(new BigDecimal("123.45"))).isEqualByComparingTo("2");
  }

  @Test
  void qrRoundTripAndKnownCrcVector() {
    var qr = new QrService();
    assertThat(QrService.crc16("123456789")).isEqualTo(0x29b1);
    String text =
        qr.build("COFFEE", "Coffee Shop", "Dhaka", "5812", new BigDecimal("250.00"), "INV-7");
    var tags = qr.parse(text);
    assertThat(tags).containsEntry("54", "250.00").containsEntry("26", "COFFEE");
    assertThatThrownBy(() -> qr.parse(text.substring(0, text.length() - 1) + "X"))
        .isInstanceOf(PaymentException.class);
    assertThat(qr.image(text)).startsWith((byte) 137, (byte) 80, (byte) 78, (byte) 71);
  }

  @Test
  void emiSchedulePreservesEveryPaisa() {
    var c = new LoanCalculator();
    for (var principal : new String[] {"1000.00", "10000.01", "99999.99"})
      for (int months : new int[] {3, 6, 12, 24}) {
        var schedule =
            c.schedule(
                new BigDecimal(principal), new BigDecimal("14"), months, LocalDate.of(2026, 1, 31));
        assertThat(
                schedule.stream()
                    .map(LoanCalculator.Installment::principal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add))
            .isEqualByComparingTo(principal);
        assertThat(schedule)
            .allSatisfy(
                i -> assertThat(i.amount()).isEqualByComparingTo(i.principal().add(i.interest())));
      }
    assertThat(c.emi(new BigDecimal("1200"), BigDecimal.ZERO, 12)).isEqualByComparingTo("100");
  }

  @Test
  void valuesAndIdsValidateTheirFormat() {
    assertThatThrownBy(() -> new MobileNumber("123")).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new AccountNumber("123")).isInstanceOf(IllegalArgumentException.class);
    for (int i = 0; i < 100; i++) assertThat(Ids.transaction()).matches("[A-HJ-NP-Z2-9]{10}");
  }

  @Test
  void billsAreDeterministicAndValidateNumbers() {
    var p = new DemoBillProvider();
    assertThat(p.fetch("123456", "2026-01")).isEqualTo(p.fetch("123456", "2026-01"));
    assertThatThrownBy(() -> p.fetch("a", "2026-01")).isInstanceOf(PaymentException.class);
  }
}
