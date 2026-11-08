package com.oopay.receipt;

import java.math.BigDecimal;

public final class AmountWords {
  private static final String[] SMALL = {
    "zero",
    "one",
    "two",
    "three",
    "four",
    "five",
    "six",
    "seven",
    "eight",
    "nine",
    "ten",
    "eleven",
    "twelve",
    "thirteen",
    "fourteen",
    "fifteen",
    "sixteen",
    "seventeen",
    "eighteen",
    "nineteen"
  };
  private static final String[] TENS = {
    "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
  };

  private AmountWords() {}

  public static String of(BigDecimal amount) {
    long whole = amount.longValue();
    int paisa = amount.remainder(BigDecimal.ONE).movePointRight(2).intValue();
    String text =
        spell(whole) + " taka" + (paisa > 0 ? " and " + spell(paisa) + " paisa" : "") + " only";
    return Character.toUpperCase(text.charAt(0)) + text.substring(1);
  }

  private static String spell(long n) {
    if (n < 20) return SMALL[(int) n];
    if (n < 100) return TENS[(int) n / 10] + (n % 10 == 0 ? "" : "-" + spell(n % 10));
    if (n < 1000) return spell(n / 100) + " hundred" + (n % 100 == 0 ? "" : " " + spell(n % 100));
    for (var unit : new long[] {1_000_000_000, 1_000_000, 1000})
      if (n >= unit)
        return spell(n / unit)
            + (unit == 1000 ? " thousand" : unit == 1_000_000 ? " million" : " billion")
            + (n % unit == 0 ? "" : " " + spell(n % unit));
    return "";
  }
}
