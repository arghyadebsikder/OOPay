package com.oopay.service;

import com.oopay.audit.AuditService;
import com.oopay.domain.*;
import com.oopay.exception.*;
import com.oopay.repository.*;
import com.oopay.util.*;
import java.time.*;
import java.util.*;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class UserService {
  private final UserRepository users;
  private final AccountRepository accounts;
  private final LoginHistoryRepository logins;
  private final PasswordEncoder encoder;
  private final AuditService audit;

  public UserService(
      UserRepository users,
      AccountRepository accounts,
      LoginHistoryRepository logins,
      PasswordEncoder encoder,
      AuditService audit) {
    this.users = users;
    this.accounts = accounts;
    this.logins = logins;
    this.encoder = encoder;
    this.audit = audit;
  }

  public User current() {
    var a = SecurityContextHolder.getContext().getAuthentication();
    return users
        .findByMobile(a == null ? "" : a.getName())
        .orElseThrow(() -> new PaymentException("Sign in to continue."));
  }

  public Optional<User> optionalCurrent() {
    var a = SecurityContextHolder.getContext().getAuthentication();
    return a == null ? Optional.empty() : users.findByMobile(a.getName());
  }

  public User get(UUID id) {
    return users.findById(id).orElseThrow(() -> new PaymentException("User not found."));
  }

  public List<User> all() {
    return users.findAll();
  }

  public List<LoginHistory> logins(UUID id) {
    return logins.findTop10ByUserIdOrderByCreatedAtDesc(id);
  }

  @Transactional(noRollbackFor = AuthenticationException.class)
  public User authenticate(String mobile, String password, String ip, String device) {
    User u = users.lockByMobile(mobile).orElse(null);
    Instant now = Instant.now();
    boolean allowed =
        u != null
            && Set.of("ADMIN", "CUSTOMER", "MERCHANT").contains(u.getRole())
            && "ACTIVE".equals(u.getStatus())
            && (u.getLockedUntil() == null || !u.getLockedUntil().isAfter(now))
            && ("ADMIN".equals(u.getRole()) || u.getPinLockedUntil() == null || !u.getPinLockedUntil().isAfter(now));
    boolean matches =
        encoder.matches(
            password,
            u == null
                ? "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy"
                : ("ADMIN".equals(u.getRole()) ? u.getPasswordHash() : u.getPinHash()));
    LoginHistory h = new LoginHistory();
    h.setUserId(u == null ? null : u.getId());
    h.setMobileTried(mobile.matches("01[0-9]{9}") ? new MobileNumber(mobile).masked() : "invalid");
    h.setIp(ip);
    h.setDevice(device == null ? "" : device.substring(0, Math.min(1000, device.length())));
    h.setSuccess(allowed && matches);
    logins.save(h);
    if (!allowed || !matches) {
      if (u != null && allowed) {
        if (u.getLockedUntil() != null) {
          u.setFailedLogins(0);
          u.setLockedUntil(null);
        }
        u.setFailedLogins(u.getFailedLogins() + 1);
        if (u.getFailedLogins() >= 5) {
          u.setLockedUntil(now.plusSeconds(900));
          audit.log("AUTH", "ACCOUNT_LOCKED", "User", u.getId().toString(), "FAILED", Map.of());
        }
      }
      audit.log(
          "AUTH",
          "LOGIN_FAILED",
          "User",
          u == null ? null : u.getId().toString(),
          "FAILED",
          Map.of("reason", "Invalid credentials or locked account"));
      throw new BadCredentialsException(
          "Check your sign-in details. Locked accounts can retry after 15 minutes.");
    }
    u.setFailedLogins(0);
    u.setLockedUntil(null);
    u.setLastLoginAt(now);
    audit.log("AUTH", "LOGIN_SUCCESS", "User", u.getId().toString(), "SUCCESS", Map.of());
    return u;
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = InvalidPinException.class)
  public void verifyPin(UUID userId, String pin) {
    User u = users.lockById(userId).orElseThrow();
    if (!"ACTIVE".equals(u.getStatus())) throw new AccountBlockedException();
    Instant now = Instant.now();
    if (u.getPinLockedUntil() != null && u.getPinLockedUntil().isAfter(now))
      throw new InvalidPinException(
          "Money actions are locked for 30 minutes after three wrong PINs.");
    if (u.getPinLockedUntil() != null) {
      u.setFailedPins(0);
      u.setPinLockedUntil(null);
    }
    if (pin == null || !encoder.matches(pin, u.getPinHash())) {
      u.setFailedPins(u.getFailedPins() + 1);
      if (u.getFailedPins() >= 3) u.setPinLockedUntil(now.plusSeconds(1800));
      audit.log(
          "AUTH",
          "PIN_FAILED",
          "User",
          u.getId().toString(),
          "FAILED",
          Map.of("attempt", String.valueOf(u.getFailedPins())));
      throw new InvalidPinException(
          "That PIN is incorrect. " + Math.max(0, 3 - u.getFailedPins()) + " attempts remain.");
    }
    u.setFailedPins(0);
    u.setPinLockedUntil(null);
  }

  @Transactional
  public User register(String name, String mobile, String email, String password, String pin) {
    validatePassword(password);
    return registerHashed(name, mobile, email, encoder.encode(password), pin);
  }

  @Transactional
  public User registerHashed(String name, String mobile, String email, String hash, String pin) {
    new MobileNumber(mobile);
    if (users.findByMobile(mobile).isPresent())
      throw new PaymentException("This mobile already has a wallet. Sign in instead.");
    if (pin == null || !pin.matches("[0-9]{5}"))
      throw new PaymentException("Choose a 5-digit PIN.");
    User u = new User();
    u.setFullName(name);
    u.setMobile(mobile);
    u.setEmail(email);
    u.setPasswordHash(hash);
    u.setPinHash(encoder.encode(pin));
    u.setRole("CUSTOMER");
    u.setStatus("ACTIVE");
    users.save(u);
    accounts.save(new Account(u.getId(), Ids.account(), "CUSTOMER", name));
    audit.log("AUTH", "REGISTERED", "User", u.getId().toString(), "SUCCESS", Map.of());
    return u;
  }

  @Transactional
  public void changePassword(String old, String value) {
    User u = current();
    if (!"ADMIN".equals(u.getRole())) throw new PaymentException("Wallets use a PIN, not a password.");
    requirePassword(old);
    validatePassword(value);
    u.setPasswordHash(encoder.encode(value));
    users.save(u);
    audit.log("AUTH", "PASSWORD_CHANGED", "User", u.getId().toString(), "SUCCESS", Map.of());
  }

  @Transactional
  public void changePin(String password, String value) {
    User u = current();
    verifyPin(u.getId(), password);
    if (!value.matches("[0-9]{5}"))
      throw new PaymentException("Use exactly 5 digits for your PIN.");
    u.setPinHash(encoder.encode(value));
    u.setFailedPins(0);
    u.setPinLockedUntil(null);
    users.save(u);
    audit.log("AUTH", "PIN_CHANGED", "User", u.getId().toString(), "SUCCESS", Map.of());
  }

  public void requirePassword(String password) {
    if (password == null || !encoder.matches(password, current().getPasswordHash()))
      throw new PaymentException("Your password is incorrect. Please try again.");
  }

  @Transactional
  public User googleLogin(String subject) {
    User u = users.findByGoogleSubject(subject).orElseThrow(() -> new BadCredentialsException("Link Google from your wallet profile first."));
    if (!Set.of("CUSTOMER", "MERCHANT").contains(u.getRole()) || !"ACTIVE".equals(u.getStatus())
        || (u.getLockedUntil() != null && u.getLockedUntil().isAfter(Instant.now())))
      throw new BadCredentialsException("This wallet is unavailable.");
    u.setLastLoginAt(Instant.now());
    audit.log("AUTH", "GOOGLE_LOGIN", "User", u.getId().toString(), "SUCCESS", Map.of());
    return u;
  }

  @Transactional
  public User linkGoogle(UUID userId, String subject) {
    User u = users.lockById(userId).orElseThrow();
    if (!Set.of("CUSTOMER", "MERCHANT").contains(u.getRole()) || !"ACTIVE".equals(u.getStatus()))
      throw new BadCredentialsException("Google is available for active wallets only.");
    var existing = users.findByGoogleSubject(subject);
    if (existing.isPresent() && !existing.get().getId().equals(userId))
      throw new BadCredentialsException("That Google account is already linked to another wallet.");
    u.setGoogleSubject(subject);
    audit.log("AUTH", "GOOGLE_LINKED", "User", u.getId().toString(), "SUCCESS", Map.of());
    return u;
  }

  public static void validatePassword(String value) {
    if (value == null || value.length() < 8 || value.length() > 72)
      throw new PaymentException("Use a password between 8 and 72 characters.");
  }
}
