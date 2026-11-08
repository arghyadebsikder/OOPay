package com.oopay.admin;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.payment.*;
import com.oopay.qr.QrService;
import com.oopay.receipt.*;
import com.oopay.service.*;
import com.oopay.web.CustomerController;
import jakarta.servlet.http.HttpSession;
import java.math.*;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {
  private final AdminService admin;
  private final UserService users;
  private final AccountService accounts;
  private final DashboardService stats;
  private final HistoryService history;
  private final ReceiptService receipts;
  private final PdfReceiptRenderer pdf;
  private final LoanService loans;
  private final SettingsService settings;
  private final CatalogService catalog;
  private final PaymentEngine engine;
  private final QrService qr;
  private final AuditService audit;

  public AdminController(
      AdminService admin,
      UserService users,
      AccountService accounts,
      DashboardService stats,
      HistoryService history,
      ReceiptService receipts,
      PdfReceiptRenderer pdf,
      LoanService loans,
      SettingsService settings,
      CatalogService catalog,
      PaymentEngine engine,
      QrService qr,
      AuditService audit) {
    this.admin = admin;
    this.users = users;
    this.accounts = accounts;
    this.stats = stats;
    this.history = history;
    this.receipts = receipts;
    this.pdf = pdf;
    this.loans = loans;
    this.settings = settings;
    this.catalog = catalog;
    this.engine = engine;
    this.qr = qr;
    this.audit = audit;
  }

  @GetMapping("/profile")
  public String profile(Model m) {
    m.addAttribute("pageTitle", "Profile & security");
    return "admin/profile";
  }

  @PostMapping("/profile/password")
  public String password(@RequestParam String currentPassword, @RequestParam String password, RedirectAttributes flash) {
    users.changePassword(currentPassword, password);
    flash.addFlashAttribute("message", "Administrator password updated.");
    return "redirect:/admin/profile";
  }

  @GetMapping("/dashboard")
  public String dashboard(Model m) {
    m.addAttribute("stats", stats.stats(null));
    m.addAttribute("recentAudit", admin.audit(Map.of()).getContent().stream().limit(6).toList());
    m.addAttribute("pageTitle", "System overview");
    return "admin/dashboard";
  }

  @GetMapping("/users")
  public String users(
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "") String status,
      Model m) {
    m.addAttribute(
        "users",
        users.all().stream()
            .filter(
                u ->
                    (u.getFullName() + " " + u.getMobile()).toLowerCase().contains(q.toLowerCase())
                        && (status.isBlank() || u.getStatus().equals(status)))
            .toList());
    m.addAttribute("pageTitle", "Customers & users");
    return "admin/users";
  }

  @GetMapping("/users/{id}")
  public String user(@PathVariable UUID id, @RequestParam(defaultValue="0") String page, Model m) {
    var u = users.get(id);
    m.addAttribute("user", u);
    m.addAttribute("logins", users.logins(id));
    m.addAttribute(
        "account",
        accounts.all().stream().filter(a -> id.equals(a.getUserId())).findFirst().orElse(null));
    m.addAttribute("transactions", history.search(null, Map.of("user", id.toString(), "page", page)));
    m.addAttribute("pageTitle", u.getFullName());
    return "admin/user";
  }

  @PostMapping("/users/{id}")
  public String user(
      @PathVariable UUID id,
      @RequestParam String action,
      @RequestParam(defaultValue = "") String value,
      RedirectAttributes f) {
    admin.userAction(id, action, value, users.current());
    f.addFlashAttribute("message", "User updated. The action is recorded in the audit log.");
    return "redirect:/admin/users/" + id;
  }

  @GetMapping("/accounts")
  public String accounts(Model m, HttpSession session) {
    m.addAttribute("accounts", accounts.all());
    m.addAttribute("pageTitle", "Accounts & balances");
    String token = UUID.randomUUID().toString();
    session.setAttribute("adjustToken", token);
    m.addAttribute("token", token);
    return "admin/accounts";
  }

  @PostMapping("/accounts/adjust")
  public String adjust(
      @RequestParam UUID account,
      @RequestParam BigDecimal amount,
      @RequestParam String direction,
      @RequestParam String reason,
      @RequestParam String password,
      @RequestParam String token,
      HttpSession session) {
    users.requirePassword(password);
    if (!token.equals(session.getAttribute("adjustToken")))
      throw new PaymentException("Refresh the accounts page before another adjustment.");
    var t = admin.adjust(account, amount, direction, reason, users.current(), token);
    return "redirect:/admin/transactions/" + t.getTrxId();
  }

  @GetMapping("/transactions")
  public String transactions(@RequestParam Map<String, String> f, Model m) {
    m.addAttribute("result", history.search(null, f));
    m.addAttribute("filters", f);
    m.addAttribute("users", users.all());
    m.addAttribute("pageTitle", "All transactions");
    return "customer/history";
  }

  @GetMapping("/transactions/{id}")
  public String transaction(@PathVariable String id, Model m) {
    var t = history.get(id);
    m.addAttribute("transaction", t);
    m.addAttribute("from", accounts.get(t.getFromAccountId()));
    m.addAttribute("to", accounts.get(t.getToAccountId()));
    m.addAttribute("receipt", receipts.forTransaction(t.getId()).orElse(null));
    m.addAttribute("ledger", history.ledger(t.getId()));
    m.addAttribute("events", admin.audit(Map.of("entityId", t.getTrxId())).getContent());
    m.addAttribute("pageTitle", "Transaction details");
    return "customer/transaction";
  }

  @PostMapping("/transactions/{id}/reverse")
  public String reverse(
      @PathVariable String id, @RequestParam String reason, @RequestParam String password) {
    users.requirePassword(password);
    var t = engine.reverse(history.get(id), users.current().getId(), reason);
    return "redirect:/admin/transactions/" + t.getTrxId();
  }

  @GetMapping("/receipt/{number}")
  public String receipt(@PathVariable String number, Model m) {
    m.addAttribute("receipt", receipts.get(number));
    m.addAttribute("pageTitle", "Receipt");
    return "receipt/view";
  }

  @GetMapping("/receipt/{number}/pdf")
  public ResponseEntity<byte[]> receiptPdf(@PathVariable String number) {
    return protectedDownload(
        pdf.render(receipts.get(number)), "application/pdf", number + ".pdf");
  }

  @GetMapping({
    "/merchants",
    "/operators",
    "/packages",
    "/billers",
    "/institutions",
    "/fee-types",
    "/charges",
    "/loan-products"
  })
  public String catalog(
      jakarta.servlet.http.HttpServletRequest request,
      @RequestParam(required = false) String edit,
      Model m) {
    String key = request.getRequestURI().substring(7);
    var definition = admin.definition(key);
    var rows = admin.rows(key);
    m.addAttribute("definition", definition);
    m.addAttribute("rows", rows);
    m.addAttribute("catalogKey", key);
    m.addAttribute(
        "editing",
        rows.stream().filter(r -> r.id().toString().equals(edit)).findFirst().orElse(null));
    m.addAttribute("operators", catalog.all(Operator.class));
    m.addAttribute("institutions", catalog.all(Institution.class));
    m.addAttribute("pageTitle", definition.title());
    return "admin/catalog";
  }

  @PostMapping("/catalog/{key}")
  public String catalog(
      @PathVariable String key, @RequestParam Map<String, String> f, RedirectAttributes flash) {
    admin.saveCatalog(key, f.get("id"), f);
    flash.addFlashAttribute("message", "Record saved. Your changes are in the audit log.");
    return "redirect:/admin/" + key;
  }

  @GetMapping("/merchants/{id}/qr")
  public String merchantQr(
      @PathVariable UUID id, @RequestParam(required = false) BigDecimal amount, Model m) {
    var merchant = catalog.get(Merchant.class, id.toString());
    if (amount != null
        && (amount.signum() <= 0
            || amount.scale() > 2
            || amount.compareTo(new BigDecimal("50000")) > 0))
      throw new PaymentException("Enter an amount between 0.01 and 50,000.");
    m.addAttribute("merchant", merchant);
    m.addAttribute("amount", amount);
    m.addAttribute(
        "payload",
        qr.build(
            merchant.getMerchantCode(),
            merchant.getName(),
            merchant.getCity(),
            merchant.getMcc(),
            amount,
            null));
    m.addAttribute("pageTitle", "Merchant QR");
    return "admin/qr";
  }

  @GetMapping("/merchants/{id}/qr.png")
  public ResponseEntity<byte[]> merchantImage(
      @PathVariable UUID id, @RequestParam(required = false) BigDecimal amount) {
    var m = catalog.get(Merchant.class, id.toString());
    return CustomerController.download(
        qr.image(qr.build(m.getMerchantCode(), m.getName(), m.getCity(), m.getMcc(), amount, null)),
        "image/png",
        m.getMerchantCode() + ".png");
  }

  @GetMapping("/loans")
  public String loans(Model m) {
    m.addAttribute("loans", loans.all());
    m.addAttribute("users", users.all());
    m.addAttribute("pageTitle", "Loan applications");
    return "admin/loans";
  }

  @PostMapping("/loans/{id}/decision")
  public String decide(
      @PathVariable UUID id,
      @RequestParam String decision,
      @RequestParam String remark,
      RedirectAttributes f) {
    if (!Set.of("approve", "reject").contains(decision))
      throw new PaymentException("Choose approve or reject.");
    loans.decide(id, users.current(), decision.equals("approve"), remark);
    f.addFlashAttribute("message", "Loan decision saved.");
    return "redirect:/admin/loans";
  }

  @PostMapping("/loans/jobs")
  public String jobs(RedirectAttributes f) {
    loans.dailyJobs();
    f.addFlashAttribute("message", "Daily loan checks completed.");
    return "redirect:/admin/loans";
  }

  @GetMapping("/ledger-check")
  public String ledger(Model m) {
    m.addAttribute("result", admin.checkLedger());
    m.addAttribute("pageTitle", "Ledger integrity");
    return "admin/ledger";
  }

  @PostMapping("/ledger-check")
  public String runLedger(RedirectAttributes f) {
    var r = admin.checkLedger();
    audit.log(
        "SYSTEM",
        "LEDGER_CHECK_RUN",
        "Ledger",
        null,
        r.balanced() ? "SUCCESS" : "FAILED",
        Map.of("debits", r.debits().toString(), "credits", r.credits().toString()));
    f.addFlashAttribute("message", "Ledger check completed and recorded.");
    return "redirect:/admin/ledger-check";
  }

  @GetMapping("/audit")
  public String audit(@RequestParam Map<String, String> f, Model m) {
    m.addAttribute("result", admin.audit(f));
    m.addAttribute("filters", f);
    m.addAttribute("users", users.all());
    m.addAttribute("pageTitle", "Audit trail");
    return "admin/audit";
  }

  @GetMapping("/audit.csv")
  public ResponseEntity<byte[]> auditCsv(@RequestParam Map<String, String> f) {
    StringBuilder s = new StringBuilder("Time,Actor,Category,Action,Entity,Result,IP,Details\r\n");
    Map<String, String> filters = new HashMap<>(f);
    int page = 0;
    org.springframework.data.domain.Page<AuditLog> result;
    do {
      filters.put("page", String.valueOf(page++));
      result = admin.audit(filters);
      for (var a : result)
        s.append(
                String.join(
                    ",",
                    List.of(
                            a.getCreatedAt().toString(),
                            String.valueOf(a.getActorUserId()),
                            a.getCategory(),
                            a.getAction(),
                            String.valueOf(a.getEntityId()),
                            a.getResult(),
                            String.valueOf(a.getIp()),
                            a.getDetails().toString())
                        .stream()
                        .map(HistoryService::csvCell)
                        .toList()))
            .append("\r\n");
    } while (result.hasNext());
    return protectedDownload(
        s.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),
        "text/csv",
        "oopay-audit.csv");
  }

  @GetMapping("/settings")
  public String settings(Model m) {
    m.addAttribute("settings", settings.all());
    m.addAttribute("pageTitle", "Application settings");
    return "admin/settings";
  }

  @PostMapping("/settings")
  public String settings(@RequestParam Map<String, String> f, RedirectAttributes flash) {
    admin.settings(f);
    flash.addFlashAttribute("message", "Settings updated.");
    return "redirect:/admin/settings";
  }

  @GetMapping("/reports")
  public String reports(@RequestParam Map<String, String> f, Model m) {
    m.addAttribute("stats", stats.stats(null));
    m.addAttribute("transactions", history.export(null, f));
    m.addAttribute("pageTitle", "Reports & insights");
    return "admin/reports";
  }

  private ResponseEntity<byte[]> protectedDownload(byte[] bytes, String media, String filename) {
    return CustomerController.secureDownload(bytes, media, filename,
        accounts.forUser(users.current().getId()).getAccountNo());
  }

  @GetMapping("/reports.csv")
  public ResponseEntity<byte[]> reportCsv(@RequestParam Map<String, String> f) {
    return protectedDownload(
        history.csv(history.export(null, f)).getBytes(java.nio.charset.StandardCharsets.UTF_8),
        "text/csv",
        "oopay-report.csv");
  }
}
