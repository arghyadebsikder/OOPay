package com.oopay.web;

import com.oopay.qr.QrService;
import com.oopay.receipt.ReceiptService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class VerifyController {
  private final ReceiptService receipts;
  private final QrService qr;
  private final String baseUrl;

  public VerifyController(
      ReceiptService receipts, QrService qr, @Value("${oopay.base-url}") String baseUrl) {
    this.receipts = receipts;
    this.qr = qr;
    this.baseUrl = baseUrl;
  }

  @GetMapping("/verify/{number}")
  public String verify(@PathVariable String number, Model m) {
    var r = receipts.get(number);
    m.addAttribute("number", r.getReceiptNo());
    m.addAttribute("amount", r.getSnapshot().get("amount"));
    m.addAttribute("date", r.getSnapshot().get("date"));
    return "receipt/verify";
  }

  @GetMapping(value = "/verify/{number}/qr", produces = "image/png")
  @ResponseBody
  public byte[] image(@PathVariable String number) {
    receipts.get(number);
    return qr.image(baseUrl + "/verify/" + number);
  }
}
