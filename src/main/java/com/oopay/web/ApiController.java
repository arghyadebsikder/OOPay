package com.oopay.web;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.qr.QrService;
import com.oopay.service.*;
import com.oopay.util.Display;
import java.math.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ApiController {
  private final AccountService accounts;
  private final OperatorDetector operators;
  private final CatalogService catalog;
  private final BillProvider bills;
  private final QrService qr;
  private final LoanService loans;
  private final LoanCalculator calculator;
  private final DashboardService stats;
  private final UserService users;
  private final AuditService audit;

  public ApiController(
      AccountService accounts,
      OperatorDetector operators,
      CatalogService catalog,
      BillProvider bills,
      QrService qr,
      LoanService loans,
      LoanCalculator calculator,
      DashboardService stats,
      UserService users,
      AuditService audit) {
    this.accounts = accounts;
    this.operators = operators;
    this.catalog = catalog;
    this.bills = bills;
    this.qr = qr;
    this.loans = loans;
    this.calculator = calculator;
    this.stats = stats;
    this.users = users;
    this.audit = audit;
  }

  @GetMapping("/lookup/recipient")
  public ApiResponse<?> recipient(@RequestParam String q) {
    var a = accounts.recipient(q);
    return ApiResponse.ok(
        Map.of(
            "name",
            new Display().name(a.getName()),
            "account",
            new Display().mask(a.getAccountNo())));
  }

  @GetMapping("/lookup/operator")
  public ApiResponse<?> operator(@RequestParam String mobile) {
    var o = operators.detect(mobile);
    return ApiResponse.ok(Map.of("id", o.getId(), "name", o.getName()));
  }

  @GetMapping("/merchants")
  public ApiResponse<?> merchants(@RequestParam(defaultValue = "") String query) {
    return ApiResponse.ok(
        catalog.merchants(query).stream()
            .map(
                m ->
                    Map.of(
                        "id",
                        m.getId(),
                        "name",
                        m.getName(),
                        "category",
                        m.getCategory(),
                        "code",
                        m.getMerchantCode()))
            .toList());
  }

  @GetMapping("/institutions")
  public ApiResponse<?> institutions(
      @RequestParam(defaultValue = "") String query, @RequestParam(defaultValue = "") String type) {
    return ApiResponse.ok(
        catalog.institutions(query, type).stream()
            .map(
                i ->
                    Map.of(
                        "id",
                        i.getId(),
                        "name",
                        i.getName(),
                        "kind",
                        i.getKind(),
                        "city",
                        i.getCity()))
            .toList());
  }

  @PostMapping("/bills/fetch")
  public ApiResponse<?> bill(
      @RequestParam String biller,
      @RequestParam String customerNo,
      @RequestParam String billMonth) {
    var b = catalog.get(Biller.class, biller);
    if (!b.isActive()) throw new com.oopay.exception.PaymentException("Choose an active biller.");
    return ApiResponse.ok(bills.fetch(customerNo, billMonth));
  }

  @PostMapping("/qr/parse")
  public ApiResponse<?> qr(@RequestParam String payload) {
    try {
      var parsed = qr.parse(payload);
      String receiver = parsed.get("26");
      String name =
          catalog.merchants("").stream()
              .filter(m -> m.getMerchantCode().equals(receiver))
              .map(Merchant::getName)
              .findFirst()
              .orElseGet(() -> new Display().name(accounts.recipient(receiver).getName()));
      return ApiResponse.ok(
          Map.of(
              "name",
              name,
              "amount",
              parsed.getOrDefault("54", ""),
              "dynamic",
              "12".equals(parsed.get("01"))));
    } catch (com.oopay.exception.PaymentException e) {
      audit.failure("SECURITY", "QR_CHECKSUM_FAILED", "QR", null, e.getMessage());
      throw e;
    }
  }

  @GetMapping("/loans/emi")
  public ApiResponse<?> emi(
      @RequestParam BigDecimal amount, @RequestParam int months, @RequestParam UUID product) {
    var p = loans.product(product);
    if (amount.compareTo(p.getMinAmount()) < 0
        || amount.compareTo(p.getMaxAmount()) > 0
        || !Arrays.asList(p.getTenures().split(",")).contains(String.valueOf(months)))
      throw new com.oopay.exception.PaymentException(
          "Choose an amount and tenure within product limits.");
    var schedule =
        calculator.schedule(
            amount, p.getAnnualRate(), months, java.time.LocalDate.now(Display.DHAKA));
    var interest =
        schedule.stream()
            .map(LoanCalculator.Installment::interest)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    return ApiResponse.ok(
        Map.of(
            "emi",
            calculator.emi(amount, p.getAnnualRate(), months),
            "interest",
            interest,
            "total",
            amount.add(interest)));
  }

  @GetMapping("/stats/me")
  public ApiResponse<?> me() {
    return ApiResponse.ok(stats.stats(accounts.forUser(users.current().getId()).getId()));
  }

  @GetMapping("/admin/stats")
  public ApiResponse<?> admin() {
    return ApiResponse.ok(stats.stats(null));
  }

  @GetMapping("/session")
  public ApiResponse<?> session() {
    return ApiResponse.ok(Map.of("active", true));
  }
}
