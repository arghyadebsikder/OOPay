package com.oopay.web;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.payment.*;
import com.oopay.qr.QrService;
import com.oopay.receipt.*;
import com.oopay.service.*;
import jakarta.servlet.http.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/app")
public class CustomerController {
  private final UserService users;
  private final AccountService accounts;
  private final CatalogService catalog;
  private final DashboardService dashboard;
  private final HistoryService history;
  private final ProfileService profile;
  private final PaymentPreparationService prepare;
  private final PaymentFacade payments;
  private final FeeService fees;
  private final ReceiptService receipts;
  private final PdfReceiptRenderer pdf;
  private final LoanService loans;
  private final QrService qr;

  public CustomerController(
      UserService users,
      AccountService accounts,
      CatalogService catalog,
      DashboardService dashboard,
      HistoryService history,
      ProfileService profile,
      PaymentPreparationService prepare,
      PaymentFacade payments,
      FeeService fees,
      ReceiptService receipts,
      PdfReceiptRenderer pdf,
      LoanService loans,
      QrService qr) {
    this.users = users;
    this.accounts = accounts;
    this.catalog = catalog;
    this.dashboard = dashboard;
    this.history = history;
    this.profile = profile;
    this.prepare = prepare;
    this.payments = payments;
    this.fees = fees;
    this.receipts = receipts;
    this.pdf = pdf;
    this.loans = loans;
    this.qr = qr;
  }

  @GetMapping("/dashboard")
  public String dashboard(Model m) {
    var a = accounts.forUser(users.current().getId());
    m.addAttribute("stats", dashboard.stats(a.getId()));
    m.addAttribute(
        "recent", history.search(a.getId(), Map.of()).getContent().stream().limit(5).toList());
    m.addAttribute("pageTitle", "Overview");
    m.addAttribute(
        "services",
        List.of(
            TransactionType.SEND_MONEY,
            TransactionType.ADD_MONEY,
            TransactionType.RECHARGE,
            TransactionType.MERCHANT_PAY,
            TransactionType.QR_PAY,
            TransactionType.BILL_PAY,
            TransactionType.EDU_PAY));
    return "customer/dashboard";
  }

  @GetMapping({"/send", "/add-money", "/recharge", "/pay", "/bills", "/education"})
  public String details(HttpServletRequest req, Model m) {
    TransactionType type = type(req.getRequestURI().substring(5));
    m.addAttribute("type", type);
    m.addAttribute("pageTitle", type.getLabel());
    m.addAttribute("step", 1);
    m.addAttribute("contacts", profile.contacts(users.current().getId()));
    m.addAttribute("operators", catalog.all(Operator.class));
    m.addAttribute("packages", catalog.all(RechargePackage.class));
    m.addAttribute("merchants", catalog.merchants(""));
    m.addAttribute("billers", catalog.all(Biller.class).stream().filter(Biller::isActive).toList());
    m.addAttribute("institutions", catalog.institutions("", ""));
    m.addAttribute("feeTypes", catalog.all(FeeType.class));
    m.addAttribute("rule", fees.rule(type));
    m.addAttribute("month", YearMonth.now(com.oopay.util.Display.DHAKA).toString());
    return "customer/payment";
  }

  @PostMapping("/{feature}/review")
  public String review(
      @PathVariable String feature, @RequestParam Map<String, String> form, HttpSession session) {
    var request = prepare.prepare(users.current(), type(feature), form);
    saveFlow(session, request);
    return "redirect:/app/" + feature + "/review?token=" + request.idempotencyKey();
  }

  @GetMapping({"/{feature}/review", "/{feature}/pin", "/loans/review", "/loans/pin"})
  public String reviewPage(
      @PathVariable(required = false) String feature,
      @RequestParam String token,
      HttpSession session,
      HttpServletRequest req,
      Model m) {
    if (feature == null) feature = "loans";
    var r = flow(session, token);
    m.addAttribute("payment", r);
    m.addAttribute("fee", fees.fee(r.type(), r.amount()));
    m.addAttribute("from", accounts.get(r.fromAccountId()));
    m.addAttribute("to", accounts.get(r.toAccountId()));
    m.addAttribute("step", req.getRequestURI().endsWith("/pin") ? 3 : 2);
    m.addAttribute("feature", feature);
    m.addAttribute("pageTitle", r.type().getLabel());
    return "customer/review";
  }

  @PostMapping("/{feature}/confirm")
  public String confirm(
      @PathVariable String feature,
      @RequestParam String token,
      @RequestParam String pin,
      HttpSession session,
      RedirectAttributes flash) {
    var request = flow(session, token);
    try {
      var t = payments.pay(request, pin);
      return "redirect:/app/" + feature + "/done?trx=" + t.getTrxId();
    } catch (PaymentException e) {
      flash.addFlashAttribute("error", e.getMessage());
      return "redirect:/app/" + feature + "/pin?token=" + token;
    }
  }

  @GetMapping({"/{feature}/done", "/loans/done"})
  public String done(@RequestParam String trx, Model m) {
    var t = history.get(trx);
    history.requireAccess(t, users.current());
    if (!"SUCCESS".equals(t.getStatus()))
      throw new PaymentException("This transaction is not complete.");
    m.addAttribute("transaction", t);
    m.addAttribute("receipt", receipts.forTransaction(t.getId()).orElseThrow());
    m.addAttribute("to", accounts.get(t.getToAccountId()));
    m.addAttribute("pageTitle", "Payment complete");
    return "customer/success";
  }

  @GetMapping("/history")
  public String history(@RequestParam Map<String, String> f, Model m) {
    m.addAttribute("result", history.search(accounts.forUser(users.current().getId()).getId(), f));
    m.addAttribute("filters", f);
    m.addAttribute("pageTitle", "Transaction history");
    return "customer/history";
  }

  @GetMapping("/history/{trxId}")
  public String detail(@PathVariable String trxId, Model m) {
    var t = history.get(trxId);
    history.requireAccess(t, users.current());
    m.addAttribute("transaction", t);
    m.addAttribute("receipt", receipts.forTransaction(t.getId()).orElse(null));
    m.addAttribute("from", accounts.get(t.getFromAccountId()));
    m.addAttribute("to", accounts.get(t.getToAccountId()));
    m.addAttribute("pageTitle", "Transaction details");
    return "customer/transaction";
  }

  @GetMapping("/history.csv")
  public ResponseEntity<byte[]> csv(@RequestParam Map<String, String> f) {
    return protectedDownload(
        history
            .csv(history.export(accounts.forUser(users.current().getId()).getId(), f))
            .getBytes(java.nio.charset.StandardCharsets.UTF_8),
        "text/csv",
        "oopay-transactions.csv");
  }

  @GetMapping("/statement")
  public ResponseEntity<byte[]> statement(@RequestParam Map<String, String> f) {
    var user = users.current();
    var account = accounts.forUser(user.getId());
    var list = history.export(account.getId(), f);
    Instant first = list.isEmpty() ? Instant.now() : list.getFirst().getCreatedAt();
    Instant last = list.isEmpty() ? Instant.now() : list.getLast().getCreatedAt().plusNanos(1);
    return protectedDownload(
        pdf.statement(
            user.getFullName(),
            list,
            account.getId(),
            history.balanceAt(account.getId(), first),
            history.balanceAt(account.getId(), last)),
        "application/pdf",
        "oopay-statement.pdf");
  }

  @GetMapping("/receipt/{number}")
  public String receipt(@PathVariable String number, Model m) {
    var r = receipts.get(number);
    history.requireAccess(history.byId(r.getTransactionId()), users.current());
    m.addAttribute("receipt", r);
    m.addAttribute("pageTitle", "Your receipt");
    return "receipt/view";
  }

  @GetMapping("/receipt/{number}/pdf")
  public ResponseEntity<byte[]> receiptPdf(@PathVariable String number) {
    var r = receipts.get(number);
    history.requireAccess(history.byId(r.getTransactionId()), users.current());
    return protectedDownload(pdf.render(r), "application/pdf", number + ".pdf");
  }

  @GetMapping({"/profile", "/contacts", "/profile/password", "/profile/pin"})
  public String profile(Model m) {
    var u = users.current();
    m.addAttribute("contacts", profile.contacts(u.getId()));
    m.addAttribute("logins", users.logins(u.getId()));
    m.addAttribute("rules", fees.all());
    m.addAttribute("pageTitle", "Profile & settings");
    return "customer/profile";
  }

  @PostMapping("/profile")
  public String profile(
      @RequestParam String name, @RequestParam String email, RedirectAttributes flash) {
    profile.update(users.current(), name, email);
    flash.addFlashAttribute("message", "Your profile has been updated.");
    return "redirect:/app/profile";
  }

  @PostMapping("/profile/password")
  public String password(
      @RequestParam String currentPassword,
      @RequestParam String password,
      RedirectAttributes flash) {
    users.changePassword(currentPassword, password);
    flash.addFlashAttribute("message", "Password updated.");
    return "redirect:/app/profile";
  }

  @PostMapping("/profile/pin")
  public String pin(
      @RequestParam String currentPin, @RequestParam String pin, RedirectAttributes flash) {
    users.changePin(currentPin, pin);
    flash.addFlashAttribute("message", "PIN updated.");
    return "redirect:/app/profile";
  }

  @PostMapping("/profile/google")
  public String linkGoogle(@RequestParam String pin, HttpSession session) {
    users.verifyPin(users.current().getId(), pin);
    session.setAttribute("googleLinkUser", users.current().getId());
    session.setAttribute("googleLinkAt", Instant.now());
    return "redirect:/oauth2/authorization/google";
  }

  @PostMapping("/contacts")
  public String contact(
      @RequestParam String name,
      @RequestParam String value,
      @RequestParam(defaultValue = "PERSON") String kind,
      RedirectAttributes flash) {
    profile.saveContact(users.current(), name, value, kind);
    flash.addFlashAttribute("message", "Contact saved.");
    return "redirect:/app/contacts";
  }

  @GetMapping("/notifications")
  public String notifications(Model m) {
    m.addAttribute("notifications", profile.notifications(users.current().getId()));
    m.addAttribute("pageTitle", "Notifications");
    return "customer/notifications";
  }

  @PostMapping("/notifications/read")
  public String read() {
    profile.read(users.current().getId());
    return "redirect:/app/notifications";
  }

  @GetMapping("/loans")
  public String loans(Model m) {
    m.addAttribute("products", loans.products());
    m.addAttribute("loans", loans.mine(users.current().getId()));
    m.addAttribute("eligibility", loans.eligibility(users.current()));
    m.addAttribute("pageTitle", "A little room to grow");
    return "customer/loans";
  }

  @GetMapping("/loans/apply")
  public String apply(Model m) {
    m.addAttribute("products", loans.products());
    m.addAttribute("eligibility", loans.eligibility(users.current()));
    m.addAttribute("pageTitle", "Apply for a loan");
    return "customer/loan-apply";
  }

  @PostMapping("/loans/apply")
  public String apply(
      @RequestParam UUID product,
      @RequestParam BigDecimal amount,
      @RequestParam int months,
      @RequestParam String purpose) {
    return "redirect:/app/loans/"
        + loans.apply(users.current(), product, amount, months, purpose).getId();
  }

  @GetMapping("/loans/{id}")
  public String loan(@PathVariable UUID id, Model m) {
    var l = loans.get(id);
    if (!l.getUserId().equals(users.current().getId()))
      throw new org.springframework.security.access.AccessDeniedException("Not your loan");
    m.addAttribute("loan", l);
    m.addAttribute("product", loans.product(l.getProductId()));
    m.addAttribute("installments", loans.schedule(id));
    m.addAttribute("pageTitle", "Loan details");
    return "customer/loan-detail";
  }

  @PostMapping("/loans/{id}/pay")
  public String payLoan(
      @PathVariable UUID id,
      @RequestParam(required = false) UUID installment,
      @RequestParam(defaultValue = "false") boolean early,
      HttpSession session) {
    var r = loans.repayment(users.current(), id, installment, early);
    saveFlow(session, r);
    return "redirect:/app/loans/review?token=" + r.idempotencyKey();
  }

  @GetMapping({"/qr/scan", "/qr/my"})
  public String qr(@RequestParam(required = false) BigDecimal amount, Model m) {
    validateQrAmount(amount);
    m.addAttribute("amount", amount);
    m.addAttribute("merchants", catalog.merchants(""));
    m.addAttribute("pageTitle", "Scan. Pay. Go.");
    return "customer/qr";
  }

  @GetMapping("/qr/my.png")
  public ResponseEntity<byte[]> myQr(@RequestParam(required = false) BigDecimal amount) {
    validateQrAmount(amount);
    var a = accounts.forUser(users.current().getId());
    var merchant = catalog.merchants("").stream().filter(x -> x.getAccountId().equals(a.getId())).findFirst();
    String code = merchant.map(Merchant::getMerchantCode).orElse(a.getAccountNo());
    return download(
        qr.image(qr.build(code, a.getName(), "Dhaka", "0000", amount, null)),
        "image/png",
        "oopay-my-qr.png");
  }

  @PostMapping("/qr/review")
  public String qrReview(
      @RequestParam String payload,
      @RequestParam(required = false) String amount,
      HttpSession session) {
    var tags = qr.parse(payload);
    var merchant =
        catalog.merchants("").stream()
            .filter(x -> x.getMerchantCode().equals(tags.get("26")))
            .findFirst();
    Map<String, String> input = new HashMap<>();
    String route;
    if (merchant.isPresent()) {
      input.put("merchant", merchant.get().getId().toString());
      route = "pay";
    } else {
      input.put("recipient", tags.get("26"));
      route = "send";
    }
    input.put("amount", tags.getOrDefault("54", amount == null ? "0" : amount));
    input.put("reference", tags.getOrDefault("62", ""));
    var r =
        prepare.prepare(
            users.current(),
            merchant.isPresent() ? TransactionType.QR_PAY : TransactionType.SEND_MONEY,
            input);
    r =
        new TransactionRequest(
            r.type(),
            r.userId(),
            r.fromAccountId(),
            r.toAccountId(),
            r.amount(),
            r.note(),
            r.reference(),
            "QR",
            r.details(),
            r.idempotencyKey());
    saveFlow(session, r);
    return "redirect:/app/" + route + "/review?token=" + r.idempotencyKey();
  }

  private void validateQrAmount(BigDecimal amount) {
    if (amount != null && (amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(new BigDecimal("50000")) > 0))
      throw new PaymentException("Enter an amount between 0.01 and 50,000 with at most two decimals.");
  }

  private TransactionType type(String route) {
    return switch (route) {
      case "send" -> TransactionType.SEND_MONEY;
      case "add-money" -> TransactionType.ADD_MONEY;
      case "recharge" -> TransactionType.RECHARGE;
      case "pay" -> TransactionType.MERCHANT_PAY;
      case "bills" -> TransactionType.BILL_PAY;
      case "education" -> TransactionType.EDU_PAY;
      default -> throw new PaymentException("Payment page not found.");
    };
  }

  @SuppressWarnings("unchecked")
  private void saveFlow(HttpSession session, TransactionRequest request) {
    Map<String, TransactionRequest> flows =
        (Map<String, TransactionRequest>) session.getAttribute("flows");
    if (flows == null) flows = new LinkedHashMap<>();
    if (flows.size() >= 12) flows.remove(flows.keySet().iterator().next());
    flows.put(request.idempotencyKey(), request);
    session.setAttribute("flows", flows);
  }

  @SuppressWarnings("unchecked")
  private TransactionRequest flow(HttpSession session, String token) {
    var flows = (Map<String, TransactionRequest>) session.getAttribute("flows");
    var r = flows == null ? null : flows.get(token);
    if (r == null || !r.userId().equals(users.current().getId()))
      throw new PaymentException("This payment session expired. Enter the details again.");
    return r;
  }

  public static String timestamped(String filename) {
    String stamp = java.time.ZonedDateTime.now(com.oopay.util.Display.DHAKA)
        .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss-SSS"));
    int dot = filename.lastIndexOf('.');
    return (dot < 0 ? filename : filename.substring(0, dot)) + "_" + stamp + "_BDT"
        + (dot < 0 ? "" : filename.substring(dot));
  }

  public ResponseEntity<byte[]> protectedDownload(byte[] bytes, String media, String filename) {
    String number = accounts.forUser(users.current().getId()).getAccountNo();
    return secureDownload(bytes, media, filename, number);
  }

  public static ResponseEntity<byte[]> secureDownload(byte[] bytes, String media, String filename, String number) {
    if ("application/pdf".equals(media)) bytes = DocumentSecurity.pdf(bytes, number);
    else if ("text/csv".equals(media)) {
      bytes = DocumentSecurity.zip(bytes, timestamped(filename), number);
      filename = filename.replace(".csv", ".zip");
      media = "application/zip";
    }
    return download(bytes, media, filename);
  }

  public static ResponseEntity<byte[]> download(byte[] bytes, String media, String filename) {
    filename = timestamped(filename);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(media))
        .cacheControl(CacheControl.noStore())
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
        .body(bytes);
  }
}
