package com.oopay.admin;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.payment.*;
import com.oopay.repository.*;
import com.oopay.service.*;
import com.oopay.util.Ids;
import jakarta.persistence.criteria.Predicate;
import java.math.*;
import java.util.*;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {
  public record CatalogDefinition(
      Class<? extends BaseEntity> entity, String title, List<String> fields) {}

  public record CatalogRow(UUID id, Map<String, Object> values) {}

  public record LedgerResult(
      BigDecimal debits, BigDecimal credits, int accounts, int entries, List<String> problems) {
    public boolean balanced() {
      return debits.compareTo(credits) == 0 && problems.isEmpty();
    }
  }

  private final UserRepository users;
  private final AccountRepository accounts;
  private final CatalogRepository catalog;
  private final AuditLogRepository logs;
  private final LedgerEntryRepository ledger;
  private final PasswordEncoder encoder;
  private final AuditService audit;
  private final HandlerRegistry handlers;
  private final SettingsService settings;

  public AdminService(
      UserRepository users,
      AccountRepository accounts,
      CatalogRepository catalog,
      AuditLogRepository logs,
      LedgerEntryRepository ledger,
      PasswordEncoder encoder,
      AuditService audit,
      HandlerRegistry handlers,
      SettingsService settings) {
    this.users = users;
    this.accounts = accounts;
    this.catalog = catalog;
    this.logs = logs;
    this.ledger = ledger;
    this.encoder = encoder;
    this.audit = audit;
    this.handlers = handlers;
    this.settings = settings;
  }

  public CatalogDefinition definition(String key) {
    return switch (key) {
      case "merchants" ->
          new CatalogDefinition(
              Merchant.class,
              "Merchants",
              List.of("name", "category", "merchantCode", "city", "mcc", "active"));
      case "operators" ->
          new CatalogDefinition(Operator.class, "Operators", List.of("name", "code", "prefixes"));
      case "packages" ->
          new CatalogDefinition(
              RechargePackage.class,
              "Recharge packages",
              List.of("operatorId", "kind", "label", "price", "validityDays"));
      case "billers" ->
          new CatalogDefinition(
              Biller.class, "Billers", List.of("name", "category", "inputLabel", "active"));
      case "institutions" ->
          new CatalogDefinition(
              Institution.class, "Institutions", List.of("name", "kind", "city", "active"));
      case "fee-types" ->
          new CatalogDefinition(
              FeeType.class, "Education fees", List.of("institutionId", "name", "defaultAmount"));
      case "loan-products" ->
          new CatalogDefinition(
              LoanProduct.class,
              "Loan products",
              List.of(
                  "name",
                  "minAmount",
                  "maxAmount",
                  "annualRate",
                  "tenures",
                  "processingFeePercent",
                  "active"));
      case "charges" ->
          new CatalogDefinition(
              ChargeRule.class,
              "Charges & limits",
              List.of(
                  "trxType",
                  "feeKind",
                  "flatAmount",
                  "percent",
                  "minFee",
                  "maxFee",
                  "minAmount",
                  "maxAmount",
                  "dailyLimit",
                  "monthlyLimit"));
      default -> throw new PaymentException("This catalog was not found.");
    };
  }

  public List<CatalogRow> rows(String key) {
    return catalog.all(definition(key).entity()).stream()
        .map(e -> new CatalogRow(e.getId(), values(e, definition(key).fields())))
        .toList();
  }

  public Map<String, Object> values(Object entity, List<String> fields) {
    var bean = new BeanWrapperImpl(entity);
    Map<String, Object> map = new LinkedHashMap<>();
    fields.forEach(f -> map.put(f, bean.getPropertyValue(f)));
    return map;
  }

  @Transactional
  public void saveCatalog(String key, String id, Map<String, String> form) {
    var d = definition(key);
    boolean creating = id == null || id.isBlank();
    BaseEntity entity;
    try {
      entity =
          creating
              ? d.entity().getDeclaredConstructor().newInstance()
              : catalog.find(d.entity(), UUID.fromString(id));
    } catch (Exception e) {
      throw new PaymentException("Select a valid record.");
    }
    if (entity == null) throw new PaymentException("Record not found.");
    Map<String, Object> before = creating ? Map.of() : values(entity, d.fields());
    var bean = new BeanWrapperImpl(entity);
    for (String field : d.fields()) {
      String raw = form.getOrDefault(field, "").strip();
      Class<?> type = bean.getPropertyType(field);
      try {
        Object value;
        if (type == boolean.class) value = "true".equals(raw);
        else if (type == BigDecimal.class) {
          value = new BigDecimal(raw);
          if (((BigDecimal) value).signum() < 0
              || ((BigDecimal) value).scale() > 2
              || ((BigDecimal) value).compareTo(new BigDecimal("999999999999.99")) > 0)
            throw new IllegalArgumentException();
        } else if (type == int.class) {
          value = Integer.parseInt(raw);
          if ((int) value < 1 || (int) value > 3650) throw new IllegalArgumentException();
        } else if (type == UUID.class) value = UUID.fromString(raw);
        else if (type == TransactionType.class) value = TransactionType.valueOf(raw);
        else {
          if (raw.isBlank() || raw.length() > 100) throw new IllegalArgumentException();
          value = raw;
        }
        bean.setPropertyValue(field, value);
      } catch (Exception e) {
        throw new PaymentException("Enter a valid value for " + field + ".");
      }
    }
    if (entity instanceof ChargeRule c) {
      if (!Set.of("FLAT", "PERCENT", "SLAB").contains(c.getFeeKind())
          || c.getMinAmount().signum() <= 0
          || c.getMaxAmount().compareTo(c.getMinAmount()) < 0
          || c.getMaxFee().compareTo(c.getMinFee()) < 0
          || c.getPercent().compareTo(new BigDecimal("100")) > 0)
        throw new PaymentException("Check fee kind, amount range and percentage.");
    }
    if (entity instanceof LoanProduct p) {
      if (p.getMinAmount().signum() <= 0
          || p.getMaxAmount().compareTo(p.getMinAmount()) < 0
          || !p.getTenures().matches("[1-9][0-9]?(,[1-9][0-9]?)*")
          || p.getAnnualRate().compareTo(new BigDecimal("100")) > 0
          || p.getProcessingFeePercent().compareTo(new BigDecimal("100")) >= 0)
        throw new PaymentException("Check the loan amount range, rates and tenures.");
    }
    if (entity instanceof Merchant m && !m.getMcc().matches("[0-9]{4}"))
      throw new PaymentException("Merchant category code must have 4 digits.");
    if (entity instanceof RechargePackage p
        && catalog.find(Operator.class, p.getOperatorId()) == null)
      throw new PaymentException("Select an existing operator.");
    if (entity instanceof FeeType f
        && catalog.find(Institution.class, f.getInstitutionId()) == null)
      throw new PaymentException("Select an existing institution.");
    if (creating && bean.isWritableProperty("accountId")) {
      String type =
          switch (key) {
            case "merchants" -> "MERCHANT";
            case "billers" -> "BILLER";
            case "institutions" -> "INSTITUTION";
            default -> "OPERATOR";
          };
      Account a =
          accounts.save(
              new Account(
                  null, Ids.account(), type, String.valueOf(bean.getPropertyValue("name"))));
      bean.setPropertyValue("accountId", a.getId());
    }
    catalog.save(entity);
    audit.log(
        "ADMIN",
        key.equals("charges") ? "FEE_CHANGED" : key.toUpperCase() + "_SAVED",
        d.entity().getSimpleName(),
        entity.getId().toString(),
        "SUCCESS",
        Map.of("before", before.toString(), "after", values(entity, d.fields()).toString()));
  }

  @Transactional
  public void userAction(UUID id, String action, String value, User actor) {
    User u = users.lockById(id).orElseThrow();
    if (u.getId().equals(actor.getId()))
      throw new PaymentException("You cannot change your own administrative access.");
    String before = u.getStatus();
    switch (action) {
      case "block", "unblock" -> {
        u.setStatus(action.equals("block") ? "BLOCKED" : "ACTIVE");
        accounts.findByUserId(id).ifPresent(a -> a.setStatus(u.getStatus()));
      }
      case "unlock" -> {
        u.setFailedLogins(0);
        u.setFailedPins(0);
        u.setLockedUntil(null);
        u.setPinLockedUntil(null);
      }
      case "password" -> {
        if (!"ADMIN".equals(u.getRole())) throw new PaymentException("Wallets use a PIN, not a password.");
        UserService.validatePassword(value);
        u.setPasswordHash(encoder.encode(value));
      }
      case "pin" -> {
        if ("ADMIN".equals(u.getRole())) throw new PaymentException("Administrators use passwords.");
        if (!value.matches("[0-9]{5}")) throw new PaymentException("Use a 5-digit PIN.");
        u.setPinHash(encoder.encode(value));
        u.setFailedPins(0);
        u.setPinLockedUntil(null);
      }
      default -> throw new PaymentException("Choose a valid user action.");
    }
    audit.log(
        "ADMIN",
        "USER_" + action.toUpperCase(),
        "User",
        id.toString(),
        "SUCCESS",
        Map.of("beforeStatus", before, "afterStatus", u.getStatus()));
  }

  public PaymentTransaction adjust(
      UUID accountId,
      BigDecimal amount,
      String direction,
      String reason,
      User admin,
      String token) {
    var funding = accounts.findByName("Demo funding").orElseThrow();
    UUID from = "debit".equals(direction) ? accountId : funding.getId(),
        to = "debit".equals(direction) ? funding.getId() : accountId;
    return handlers
        .get(TransactionType.ADMIN_ADJUSTMENT)
        .process(
            new TransactionRequest(
                TransactionType.ADMIN_ADJUSTMENT,
                admin.getId(),
                from,
                to,
                amount,
                reason,
                "Admin adjustment",
                "WEB",
                Map.of("Reason", reason),
                token));
  }

  @Transactional(readOnly = true)
  public LedgerResult checkLedger() {
    BigDecimal debits = BigDecimal.ZERO, credits = BigDecimal.ZERO;
    Map<UUID, BigDecimal> nets = new HashMap<>();
    Map<UUID, BigDecimal> trxNets = new HashMap<>();
    var entries = ledger.findAll();
    for (var e : entries) {
      boolean credit = e.getDirection().equals("CREDIT");
      if (credit) credits = credits.add(e.getAmount());
      else debits = debits.add(e.getAmount());
      BigDecimal signed = credit ? e.getAmount() : e.getAmount().negate();
      nets.merge(e.getAccountId(), signed, BigDecimal::add);
      trxNets.merge(e.getTransactionId(), signed, BigDecimal::add);
    }
    List<String> problems = new ArrayList<>();
    var all = accounts.findAll();
    for (var a : all) {
      if (a.getBalance().compareTo(nets.getOrDefault(a.getId(), BigDecimal.ZERO)) != 0)
        problems.add(a.getName() + ": balance differs from ledger");
    }
    trxNets.forEach(
        (id, net) -> {
          if (net.signum() != 0) problems.add("Unbalanced transaction " + id);
        });
    return new LedgerResult(debits, credits, all.size(), entries.size(), problems);
  }

  public Page<AuditLog> audit(Map<String, String> f) {
    Specification<AuditLog> spec =
        (r, q, b) -> {
          List<Predicate> p = new ArrayList<>();
          for (String key : List.of("category", "action", "result", "entityId"))
            if (!f.getOrDefault(key, "").isBlank()) p.add(b.equal(r.get(key), f.get(key)));
          if (!f.getOrDefault("actor", "").isBlank())
            p.add(b.equal(r.get("actorUserId"), UUID.fromString(f.get("actor"))));
          if (!f.getOrDefault("q", "").isBlank())
            p.add(
                b.or(
                    b.like(b.lower(r.get("action")), "%" + f.get("q").toLowerCase() + "%"),
                    b.like(b.lower(r.get("entityId")), "%" + f.get("q").toLowerCase() + "%")));
          if (!f.getOrDefault("from", "").isBlank())
            p.add(
                b.greaterThanOrEqualTo(
                    r.get("createdAt"),
                    java.time.LocalDate.parse(f.get("from"))
                        .atStartOfDay(com.oopay.util.Display.DHAKA)
                        .toInstant()));
          if (!f.getOrDefault("to", "").isBlank())
            p.add(
                b.lessThan(
                    r.get("createdAt"),
                    java.time.LocalDate.parse(f.get("to"))
                        .plusDays(1)
                        .atStartOfDay(com.oopay.util.Display.DHAKA)
                        .toInstant()));
          return b.and(p.toArray(Predicate[]::new));
        };
    int page;
    try {
      page = Math.max(0, Integer.parseInt(f.getOrDefault("page", "0")));
    } catch (Exception e) {
      page = 0;
    }
    return logs.findAll(spec, PageRequest.of(page, 25, Sort.by("createdAt").descending()));
  }

  @Transactional
  public void settings(Map<String, String> values) {
    Map<String, String> before = new LinkedHashMap<>(), after = new LinkedHashMap<>();
    for (String key :
        List.of("demo_label", "demo_otp", "welcome_balance", "maintenance", "session_timeout")) {
      if (!values.containsKey(key)) continue;
      String value = values.get(key).trim();
      if (key.equals("demo_otp") && !value.matches("[0-9]{6}"))
        throw new PaymentException("The demo OTP must have 6 digits.");
      if (key.equals("welcome_balance")) {
        var n = new BigDecimal(value);
        if (n.signum() < 0 || n.compareTo(new BigDecimal("50000")) > 0 || n.scale() > 2)
          throw new PaymentException("Welcome balance must be between 0 and 50,000.");
      }
      if (key.equals("session_timeout")
          && (!value.matches("[0-9]{1,2}")
              || Integer.parseInt(value) < 2
              || Integer.parseInt(value) > 60))
        throw new PaymentException("Session timeout must be 2 to 60 minutes.");
      if (key.equals("maintenance") && !Set.of("true", "false").contains(value))
        throw new PaymentException("Choose a maintenance value.");
      if (key.equals("demo_label") && (value.isBlank() || value.length() > 30))
        throw new PaymentException("Use a short demo label.");
      before.put(key, settings.get(key, ""));
      settings.set(key, value);
      after.put(key, value);
    }
    audit.log(
        "SYSTEM",
        "SETTINGS_CHANGED",
        "Settings",
        null,
        "SUCCESS",
        Map.of("before", before.toString(), "after", after.toString()));
  }
}
