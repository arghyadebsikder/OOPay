package com.oopay.domain;

public enum TransactionType {
  SEND_MONEY("Send Money", "send", "send"),
  ADD_MONEY("Add Money", "plus", "add-money"),
  RECHARGE("Mobile Recharge", "smartphone", "recharge"),
  MERCHANT_PAY("Payment", "shopping-bag", "pay"),
  QR_PAY("Scan QR", "scan-line", "qr/scan"),
  BILL_PAY("Pay Bill", "receipt-text", "bills"),
  EDU_PAY("Education", "graduation-cap", "education"),
  LOAN_REPAYMENT("Loan installment", "landmark", "loans"),
  LOAN_DISBURSEMENT("Loan disbursement", "landmark", "loans"),
  REVERSAL("Reversal", "undo-2", "history"),
  ADMIN_ADJUSTMENT("Balance adjustment", "sliders-horizontal", "history");
  private final String label, icon, route;

  TransactionType(String label, String icon, String route) {
    this.label = label;
    this.icon = icon;
    this.route = route;
  }

  public String getLabel() {
    return label;
  }

  public String getIcon() {
    return icon;
  }

  public String getRoute() {
    return route;
  }
}
