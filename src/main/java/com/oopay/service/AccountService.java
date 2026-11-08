package com.oopay.service;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class AccountService {
  private final AccountRepository accounts;
  private final UserRepository users;

  public AccountService(AccountRepository accounts, UserRepository users) {
    this.accounts = accounts;
    this.users = users;
  }

  public Account forUser(UUID id) {
    return accounts
        .findByUserId(id)
        .orElseThrow(() -> new PaymentException("Wallet was not found."));
  }

  public Account get(UUID id) {
    return accounts.findById(id).orElseThrow(() -> new PaymentException("Account was not found."));
  }

  public Account system(String name) {
    return accounts.findByName(name).orElseThrow();
  }

  public List<Account> all() {
    return accounts.findAll();
  }

  public Account recipient(String value) {
    if (value == null) throw new PaymentException("Enter a mobile or account number.");
    Account a =
        value.matches("01[0-9]{9}")
            ? users
                .findByMobile(value)
                .filter(u -> "CUSTOMER".equals(u.getRole()) && "ACTIVE".equals(u.getStatus()))
                .map(u -> forUser(u.getId()))
                .orElseThrow(() -> new PaymentException("No active wallet matches this number."))
            : accounts
                .findByAccountNo(value)
                .filter(x -> "CUSTOMER".equals(x.getType()))
                .orElseThrow(() -> new PaymentException("No wallet matches this account number."));
    if (!"ACTIVE".equals(a.getStatus()))
      throw new PaymentException("This recipient cannot receive money right now.");
    return a;
  }
}
