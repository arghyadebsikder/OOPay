package com.oopay.payment;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.service.*;
import java.math.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class PaymentPreparationService {
  private final AccountService accounts;
  private final CatalogService catalog;
  private final BillProvider bills;
  private final OperatorDetector operators;
  private final FeeService fees;

  public PaymentPreparationService(
      AccountService accounts,
      CatalogService catalog,
      BillProvider bills,
      OperatorDetector operators,
      FeeService fees) {
    this.accounts = accounts;
    this.catalog = catalog;
    this.bills = bills;
    this.operators = operators;
    this.fees = fees;
  }

  public TransactionRequest prepare(User user, TransactionType type, Map<String, String> input) {
    UUID from = accounts.forUser(user.getId()).getId(), to;
    BigDecimal amount;
    try {
      amount = new Money(new BigDecimal(input.getOrDefault("amount", "0"))).amount();
    } catch (Exception e) {
      throw new PaymentException("Enter an amount with at most two decimal places.");
    }
    Map<String, String> details = new LinkedHashMap<>();
    switch (type) {
      case SEND_MONEY -> {
        to = accounts.recipient(required(input, "recipient", 12)).getId();
      }
      case ADD_MONEY -> {
        String bank = required(input, "bank", 60);
        if (!List.of("BRAC Bank", "Dutch-Bangla Bank", "City Bank", "Eastern Bank", "Sonali Bank")
            .contains(bank)) throw new PaymentException("Choose a bank from the list.");
        details.put("Bank", bank);
        to = from;
        from = accounts.system("Demo funding").getId();
      }
      case RECHARGE -> {
        String mobile = new MobileNumber(required(input, "mobile", 11)).value();
        Operator o =
            input.getOrDefault("operator", "").isBlank()
                ? operators.detect(mobile)
                : catalog.get(Operator.class, input.get("operator"));
        to = o.getAccountId();
        details.put("Mobile", mobile);
        details.put("Operator", o.getName());
        String rechargeType = required(input, "rechargeType", 12);
        if (!List.of("Prepaid", "Postpaid").contains(rechargeType))
          throw new PaymentException("Choose prepaid or postpaid.");
        details.put("Connection", rechargeType);
        if (!input.getOrDefault("packageId", "").isBlank()) {
          var pack = catalog.get(RechargePackage.class, input.get("packageId"));
          if (!pack.getOperatorId().equals(o.getId()))
            throw new PaymentException("Choose a package for this operator.");
          amount = pack.getPrice();
          details.put("Package", pack.getLabel());
        }
      }
      case MERCHANT_PAY, QR_PAY -> {
        var merchant = catalog.get(Merchant.class, required(input, "merchant", 40));
        if (!merchant.isActive()) throw new PaymentException("This merchant is unavailable.");
        to = merchant.getAccountId();
        details.put("Merchant", merchant.getName());
        details.put("Merchant code", merchant.getMerchantCode());
      }
      case BILL_PAY -> {
        var biller = catalog.get(Biller.class, required(input, "biller", 40));
        if (!biller.isActive()) throw new PaymentException("Choose an active biller.");
        var bill = bills.fetch(required(input, "customerNo", 24), required(input, "billMonth", 7));
        new MobileNumber(required(input, "mobile", 11));
        amount = bill.total();
        to = biller.getAccountId();
        details.put("billerId", biller.getId().toString());
        details.put("Biller", biller.getName());
        details.put("Customer number", bill.customerNo());
        details.put("Bill month", bill.month());
        details.put("Bill amount", bill.amount().toPlainString());
        details.put("Late fee", bill.lateFee().toPlainString());
        details.put("Customer", bill.customerName());
      }
      case EDU_PAY -> {
        var institution = catalog.get(Institution.class, required(input, "institution", 40));
        if (!institution.isActive()) throw new PaymentException("Choose an active institution.");
        to = institution.getAccountId();
        details.put("institutionId", institution.getId().toString());
        details.put("Institution", institution.getName());
        details.put("Student name", required(input, "studentName", 100));
        details.put("Student ID", required(input, "studentId", 40));
        details.put("Class / program", required(input, "program", 80));
        details.put("Term", required(input, "term", 40));
        var ft = catalog.get(FeeType.class, required(input, "feeType", 40));
        if (!ft.getInstitutionId().equals(institution.getId()))
          throw new PaymentException("Choose a fee type for your institution.");
        details.put("Fee type", ft.getName());
        new MobileNumber(required(input, "mobile", 11));
      }
      default -> throw new PaymentException("Use the appropriate payment page.");
    }
    if (from.equals(to)) throw new PaymentException("You cannot send money to yourself.");
    fees.check(fees.rule(type), amount, BigDecimal.ZERO, BigDecimal.ZERO);
    return new TransactionRequest(
        type,
        user.getId(),
        from,
        to,
        amount,
        optional(input, "note", 140),
        optional(input, "reference", 80),
        type == TransactionType.QR_PAY ? "QR" : "WEB",
        details,
        UUID.randomUUID().toString());
  }

  public static String required(Map<String, String> values, String key, int max) {
    String value = optional(values, key, max);
    if (value.isBlank())
      throw new PaymentException(
          "Complete the " + key.replaceAll("([A-Z])", " $1").toLowerCase() + " field.");
    return value;
  }

  public static String optional(Map<String, String> values, String key, int max) {
    String v = values.getOrDefault(key, "").trim();
    if (v.length() > max) throw new PaymentException("The " + key + " field is too long.");
    return v;
  }
}
