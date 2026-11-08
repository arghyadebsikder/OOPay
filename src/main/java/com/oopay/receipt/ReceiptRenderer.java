package com.oopay.receipt;

import com.oopay.domain.Receipt;

public interface ReceiptRenderer {
  byte[] render(Receipt receipt);
}
