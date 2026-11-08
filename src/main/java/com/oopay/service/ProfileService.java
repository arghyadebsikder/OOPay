package com.oopay.service;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {
  private final ContactRepository contacts;
  private final NotificationRepository notifications;
  private final UserRepository users;
  private final AccountRepository accounts;
  private final AuditService audit;

  public ProfileService(
      ContactRepository contacts,
      NotificationRepository notifications,
      UserRepository users,
      AccountRepository accounts,
      AuditService audit) {
    this.contacts = contacts;
    this.notifications = notifications;
    this.users = users;
    this.accounts = accounts;
    this.audit = audit;
  }

  public List<Contact> contacts(UUID id) {
    return contacts.findByUserId(id);
  }

  public List<Notification> notifications(UUID id) {
    return notifications.findByUserIdOrderByCreatedAtDesc(id);
  }

  public long unread(UUID id) {
    return notifications.countByUserIdAndReadFalse(id);
  }

  @Transactional
  public void read(UUID userId) {
    notifications(userId).forEach(n -> n.setRead(true));
  }

  @Transactional
  public void saveContact(User u, String name, String value, String kind) {
    if (name.isBlank() || name.length() > 80)
      throw new PaymentException("Enter a contact name, up to 80 characters.");
    if (!Set.of("PERSON", "RECHARGE", "BILL").contains(kind))
      throw new PaymentException("Choose a valid contact type.");
    if (!value.matches("01[0-9]{9}|[0-9]{12}"))
      throw new PaymentException("Enter a valid mobile or 12-digit account number.");
    Contact c =
        contacts(u.getId()).stream()
            .filter(x -> value.equals(x.getMobile()) || value.equals(x.getAccountNo()))
            .findFirst()
            .orElseGet(Contact::new);
    c.setUserId(u.getId());
    c.setName(name);
    c.setKind(kind);
    if (value.length() == 11) c.setMobile(value);
    else c.setAccountNo(value);
    contacts.save(c);
  }

  @Transactional
  public void update(User u, String name, String email) {
    if (name.strip().length() < 2
        || name.length() > 80
        || (!email.isBlank() && !email.matches("[^ @]+@[^ @]+\\.[^ @]+")))
      throw new PaymentException("Enter a valid name and email address.");
    u.setFullName(name.strip());
    u.setEmail(email.strip());
    users.save(u);
    accounts.findByUserId(u.getId()).ifPresent(a -> a.setName(name.strip()));
    audit.log("AUTH", "PROFILE_UPDATED", "User", u.getId().toString(), "SUCCESS", Map.of());
  }
}
