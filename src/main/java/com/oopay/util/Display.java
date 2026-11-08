package com.oopay.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component("display")
public class Display {
  public static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");

  public String money(BigDecimal amount) {
    NumberFormat f = NumberFormat.getNumberInstance(Locale.US);
    f.setMinimumFractionDigits(2);
    f.setMaximumFractionDigits(2);
    return "৳ " + f.format(amount == null ? BigDecimal.ZERO : amount);
  }

  public String date(Instant value) {
    return value == null
        ? "—"
        : DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(DHAKA).format(value);
  }

  public String shortDate(Instant value) {
    return DateTimeFormatter.ofPattern("dd MMM · hh:mm a").withZone(DHAKA).format(value);
  }

  public String mask(String value) {
    return value == null
        ? "—"
        : value.length() < 7
            ? value
            : value.substring(0, 3) + "•••••" + value.substring(value.length() - 3);
  }

  public String initials(String value) {
    if (value == null || value.isBlank()) return "OP";
    String[] p = value.trim().split("\\s+");
    return (p[0].substring(0, 1) + (p.length > 1 ? p[p.length - 1].substring(0, 1) : ""))
        .toUpperCase();
  }

  public String name(String value) {
    String[] p = value.split(" ");
    return p[0] + (p.length > 1 ? " " + p[p.length - 1].charAt(0) + "****" : "");
  }
}
