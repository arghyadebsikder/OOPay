package com.oopay.util;

import java.security.SecureRandom;

public final class Ids {
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

  private Ids() {}

  public static String transaction() {
    StringBuilder value = new StringBuilder();
    for (int i = 0; i < 10; i++) value.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
    return value.toString();
  }

  public static String account() {
    return "10" + String.format("%010d", RANDOM.nextLong(10_000_000_000L));
  }
}
