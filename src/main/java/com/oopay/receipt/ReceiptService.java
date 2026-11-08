package com.oopay.receipt;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.*;
import com.oopay.util.Display;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class ReceiptService {
  private final ReceiptRepository receipts;
  private final AccountRepository accounts;
  private final UserRepository users;

  public ReceiptService(
      ReceiptRepository receipts, AccountRepository accounts, UserRepository users) {
    this.receipts = receipts;
    this.accounts = accounts;
    this.users = users;
  }

  public Receipt create(PaymentTransaction t) {
    Account from = accounts.findById(t.getFromAccountId()).orElseThrow(),
        to = accounts.findById(t.getToAccountId()).orElseThrow();
    var total =
        t.getType() == TransactionType.LOAN_DISBURSEMENT
            ? t.getAmount()
            : t.getAmount().add(t.getFee());
    var builder =
        ReceiptData.builder()
            .put("trxId", t.getTrxId())
            .put("type", t.getType().getLabel())
            .put("status", t.getStatus())
            .put("date", new Display().date(t.getCreatedAt()))
            .put("from", from.getName())
            .put("to", to.getName())
            .put("fromNumber", masked(from))
            .put("toNumber", masked(to))
            .put("amount", t.getAmount())
            .put("fee", t.getFee())
            .put("total", total)
            .put("words", AmountWords.of(total))
            .put("note", t.getNote())
            .put("reference", t.getReference());
    t.getDetails()
        .forEach(
            (k, v) -> {
              if (!k.endsWith("Id")) builder.put("detail:" + k, v);
            });
    Receipt r = new Receipt();
    r.setReceiptNo("RCP-" + LocalDate.now(Display.DHAKA).getYear() + "-" + t.getTrxId());
    r.setTransactionId(t.getId());
    r.setSnapshot(builder.build().fields());
    return receipts.save(r);
  }

  private String masked(Account a) {
    return new Display()
        .mask(
            a.getUserId() == null
                ? a.getAccountNo()
                : users.findById(a.getUserId()).map(User::getMobile).orElse(a.getAccountNo()));
  }

  public Receipt get(String no) {
    return receipts
        .findByReceiptNo(no)
        .orElseThrow(() -> new PaymentException("This receipt was not found."));
  }

  public Optional<Receipt> forTransaction(UUID id) {
    return receipts.findByTransactionId(id);
  }
}
