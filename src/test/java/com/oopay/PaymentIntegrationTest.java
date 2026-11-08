package com.oopay;

import static org.assertj.core.api.Assertions.*;

import com.oopay.admin.AdminService;
import com.oopay.domain.*;
import com.oopay.exception.*;
import com.oopay.payment.*;
import com.oopay.receipt.*;
import com.oopay.repository.*;
import com.oopay.service.*;
import java.math.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class PaymentIntegrationTest {
  @Autowired UserService users;
  @Autowired AccountService accounts;
  @Autowired HandlerRegistry registry;
  @Autowired PaymentFacade payments;
  @Autowired PaymentEngine engine;
  @Autowired AdminService admin;
  @Autowired UserRepository userRepo;
  @Autowired PaymentTransactionRepository transactions;
  @Autowired ReceiptService receipts;
  @Autowired PdfReceiptRenderer pdf;
  @Autowired LoanService loans;
  @Autowired CatalogService catalog;
  @Autowired PaymentPreparationService preparation;
  @Autowired SettingsService settings;
  @Autowired FeeService fees;
  static AtomicInteger sequence = new AtomicInteger(10000);
  User payer, recipient;
  Account from, to;

  @BeforeEach
  void setUp() {
    payer =
        users.register(
            "Payment test", "019990" + sequence.incrementAndGet(), "", "DemoPass123!", "12345");
    recipient =
        users.register(
            "Recipient test", "019990" + sequence.incrementAndGet(), "", "DemoPass123!", "12345");
    payer.setCreatedAt(java.time.Instant.now().minusSeconds(86400 * 30L));
    userRepo.save(payer);
    from = accounts.forUser(payer.getId());
    to = accounts.forUser(recipient.getId());
    registry
        .get(TransactionType.ADMIN_ADJUSTMENT)
        .process(
            new TransactionRequest(
                TransactionType.ADMIN_ADJUSTMENT,
                payer.getId(),
                accounts.system("Demo funding").getId(),
                from.getId(),
                new BigDecimal("10000.00"),
                "Test funding",
                "",
                "WEB",
                Map.of(),
                UUID.randomUUID().toString()));
  }

  TransactionRequest send(String amount) {
    return new TransactionRequest(
        TransactionType.SEND_MONEY,
        payer.getId(),
        from.getId(),
        to.getId(),
        new BigDecimal(amount),
        "Test payment",
        "test",
        "WEB",
        Map.of(),
        UUID.randomUUID().toString());
  }

  @AfterEach
  void balanced() {
    assertThat(admin.checkLedger().problems()).isEmpty();
    assertThat(admin.checkLedger().balanced()).isTrue();
  }

  @Test
  void transferIsAtomicIdempotentAndProducesImmutableReceipt() {
    var r = send("1500.00");
    var t = payments.pay(r, "12345");
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("8495.00");
    assertThat(accounts.get(to.getId()).getBalance()).isEqualByComparingTo("1500.00");
    assertThat(payments.pay(r, "12345").getId()).isEqualTo(t.getId());
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("8495.00");
    var receipt = receipts.forTransaction(t.getId()).orElseThrow();
    assertThat(receipt.getSnapshot()).containsEntry("total", "1505.00");
    assertThat(pdf.render(receipt)).startsWith((byte) '%', (byte) 'P', (byte) 'D', (byte) 'F');
  }

  @Test
  void insufficientFundsRollBackAndRecordFailure() {
    assertThatThrownBy(() -> payments.pay(send("15000.00"), "12345"))
        .isInstanceOf(InsufficientBalanceException.class);
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("10000");
    assertThat(accounts.get(to.getId()).getBalance()).isEqualByComparingTo("0");
    assertThat(
            transactions.findAll().stream()
                .filter(
                    t ->
                        payer.getId().equals(t.getActorUserId()) && "FAILED".equals(t.getStatus())))
        .hasSize(1);
  }

  @Test
  void threeWrongPinsBlockEvenCorrectPin() {
    for (int i = 0; i < 3; i++)
      assertThatThrownBy(() -> payments.pay(send("100.00"), "99999"))
          .isInstanceOf(InvalidPinException.class);
    assertThatThrownBy(() -> payments.pay(send("100.00"), "12345"))
        .isInstanceOf(InvalidPinException.class);
    assertThat(userRepo.findById(payer.getId()).orElseThrow().getPinLockedUntil()).isInTheFuture();
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("10000");
  }

  @Test
  void concurrentTransfersSerializeWithoutLostUpdates() throws Exception {
    var r1 = send("4000.00");
    var r2 = send("4000.00");
    try (var executor = Executors.newFixedThreadPool(2)) {
      var gate = new CountDownLatch(1);
      Callable<PaymentTransaction> a =
          () -> {
            gate.await();
            return registry.get(TransactionType.SEND_MONEY).process(r1);
          };
      Callable<PaymentTransaction> b =
          () -> {
            gate.await();
            return registry.get(TransactionType.SEND_MONEY).process(r2);
          };
      var one = executor.submit(a);
      var two = executor.submit(b);
      gate.countDown();
      one.get(15, TimeUnit.SECONDS);
      two.get(15, TimeUnit.SECONDS);
    }
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("1990.00");
    assertThat(accounts.get(to.getId()).getBalance()).isEqualByComparingTo("8000.00");
  }

  @Test
  void concurrentDuplicateOnlyMovesMoneyOnce() throws Exception {
    var request = send("2000.00");
    try (var executor = Executors.newFixedThreadPool(2)) {
      var gate = new CountDownLatch(1);
      Callable<PaymentTransaction> action =
          () -> {
            gate.await();
            return registry.get(TransactionType.SEND_MONEY).process(request);
          };
      var one = executor.submit(action);
      var two = executor.submit(action);
      gate.countDown();
      assertThat(one.get(15, TimeUnit.SECONDS).getId())
          .isEqualTo(two.get(15, TimeUnit.SECONDS).getId());
    }
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("7995.00");
  }

  @Test
  void reversalRestoresBalancesIncludingFee() {
    var feesBefore = accounts.system("Fee collection").getBalance();
    var t = payments.pay(send("1500.00"), "12345");
    engine.reverse(t, userRepo.findByMobile("01700000005").orElseThrow().getId(), "Test reversal");
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("10000");
    assertThat(accounts.get(to.getId()).getBalance()).isEqualByComparingTo("0");
    assertThat(accounts.system("Fee collection").getBalance()).isEqualByComparingTo(feesBefore);
    assertThat(transactions.findById(t.getId()).orElseThrow().getStatus()).isEqualTo("REVERSED");
  }

  @Test
  void allPartnerPaymentsUseTheLedger() {
    var operator = catalog.all(Operator.class).getFirst();
    var merchant = catalog.merchants("").getFirst();
    var biller = catalog.all(Biller.class).getFirst();
    var school = catalog.all(Institution.class).getFirst();
    var fee =
        catalog.all(FeeType.class).stream()
            .filter(f -> f.getInstitutionId().equals(school.getId()))
            .findFirst()
            .orElseThrow();
    List<Map<String, String>> forms =
        List.of(
            Map.of(
                "amount",
                "100",
                "mobile",
                payer.getMobile(),
                "operator",
                operator.getId().toString(),
                "rechargeType",
                "Prepaid"),
            Map.of("amount", "100", "merchant", merchant.getId().toString()),
            Map.of(
                "amount",
                "1",
                "biller",
                biller.getId().toString(),
                "customerNo",
                "12345678",
                "billMonth",
                "2026-10",
                "mobile",
                payer.getMobile()),
            Map.of(
                "amount",
                "100",
                "institution",
                school.getId().toString(),
                "studentName",
                "Student",
                "studentId",
                "DEMO-1",
                "program",
                "CSE",
                "term",
                "Fall",
                "feeType",
                fee.getId().toString(),
                "mobile",
                payer.getMobile()));
    var types =
        List.of(
            TransactionType.RECHARGE,
            TransactionType.MERCHANT_PAY,
            TransactionType.BILL_PAY,
            TransactionType.EDU_PAY);
    for (int i = 0; i < types.size(); i++) {
      var t = payments.pay(preparation.prepare(payer, types.get(i), forms.get(i)), "12345");
      assertThat(t.getStatus()).isEqualTo("SUCCESS");
      assertThat(receipts.forTransaction(t.getId())).isPresent();
    }
  }

  @Test
  void loanApprovalAndSettlementBalanceAndClose() {
    payments.pay(send("10"), "12345");
    payments.pay(send("10"), "12345");
    var product =
        loans.products().stream()
            .filter(p -> p.getName().equals("Quick Loan"))
            .findFirst()
            .orElseThrow();
    var loan = loans.apply(payer, product.getId(), new BigDecimal("3000.00"), 3, "Test loan");
    loans.decide(
        loan.getId(),
        userRepo.findByMobile("01700000005").orElseThrow(),
        true,
        "Approved for test");
    assertThat(loans.get(loan.getId()).getStatus()).isEqualTo("ACTIVE");
    assertThat(loans.schedule(loan.getId())).hasSize(3);
    var r = loans.repayment(payer, loan.getId(), null, true);
    payments.pay(r, "12345");
    assertThat(loans.get(loan.getId()).getStatus()).isEqualTo("CLOSED");
  }

  @Test
  void limitsAndMaintenancePreventMoneyMovement() {
    assertThatThrownBy(
            () ->
                fees.check(
                    fees.rule(TransactionType.SEND_MONEY),
                    new BigDecimal("100"),
                    new BigDecimal("49950"),
                    BigDecimal.ZERO))
        .isInstanceOf(LimitExceededException.class);
    settings.set("maintenance", "true");
    try {
      assertThatThrownBy(() -> payments.pay(send("100"), "12345"))
          .isInstanceOf(PaymentException.class)
          .hasMessageContaining("maintenance");
    } finally {
      settings.set("maintenance", "false");
    }
    assertThat(accounts.get(from.getId()).getBalance()).isEqualByComparingTo("10000");
  }
}
