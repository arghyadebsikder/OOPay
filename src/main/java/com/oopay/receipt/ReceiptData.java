package com.oopay.receipt;

import java.util.*;

/** Builder keeps the immutable receipt snapshot independent of mutable profile data. */
public record ReceiptData(Map<String, String> fields) {
  public ReceiptData {
    fields = Map.copyOf(fields);
  }

  public static Builder builder() {
    return new Builder();
  }

  public static class Builder {
    private final Map<String, String> fields = new LinkedHashMap<>();

    public Builder put(String name, Object value) {
      fields.put(name, value == null ? "" : value.toString());
      return this;
    }

    public ReceiptData build() {
      return new ReceiptData(fields);
    }
  }
}
