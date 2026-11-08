package com.oopay.web;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.payment.*;
import com.oopay.service.*;
import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {
  private record Registration(String name, String mobile, String email, String hash) {}

  private final UserService users;
  private final SettingsService settings;
  private final PasswordEncoder encoder;
  private final AccountService accounts;
  private final HandlerRegistry handlers;

  public AuthController(
      UserService users,
      SettingsService settings,
      PasswordEncoder encoder,
      AccountService accounts,
      HandlerRegistry handlers) {
    this.users = users;
    this.settings = settings;
    this.encoder = encoder;
    this.accounts = accounts;
    this.handlers = handlers;
  }

  @GetMapping("/")
  public String landing() {
    return "landing";
  }

  @GetMapping("/login")
  public String login(Model m) {
    if (users.optionalCurrent().isPresent())
      return "redirect:"
          + (users.current().getRole().equals("ADMIN") ? "/admin/dashboard" : "/app/dashboard");
    m.addAttribute("pageTitle", "Welcome back");
    return "auth/login";
  }

  @GetMapping("/register")
  public String register(Model m) {
    m.addAttribute("step", "details");
    return "auth/register";
  }

  @PostMapping("/register")
  public String register(@RequestParam Map<String, String> f, HttpSession session, Model m) {
    String name = PaymentPreparationService.required(f, "name", 80),
        mobile = new MobileNumber(f.get("mobile")).value(),
        email = PaymentPreparationService.optional(f, "email", 100),
        password = java.util.UUID.randomUUID().toString();
    if (!email.isBlank() && !email.matches("[^ @]+@[^ @]+\\.[^ @]+"))
      throw new PaymentException("Enter a valid email address.");
    UserService.validatePassword(password);
    session.removeAttribute("otpVerified");
    session.setAttribute(
        "registration", new Registration(name, mobile, email, encoder.encode(password)));
    session.setAttribute("registrationAt", java.time.Instant.now());
    session.setAttribute("otpAttempts", 0);
    m.addAttribute("step", "verify");
    m.addAttribute("otp", settings.get("demo_otp", "123456"));
    return "auth/register";
  }

  @PostMapping("/register/verify")
  public String verify(@RequestParam String otp, HttpSession session, Model m) {
    pending(session);
    int attempts = (int) session.getAttribute("otpAttempts");
    session.setAttribute("otpAttempts", attempts + 1);
    if (attempts >= 5) {
      session.removeAttribute("registration");
      throw new PaymentException("Start registration again to get a new verification step.");
    }
    if (!settings.get("demo_otp", "123456").equals(otp)) {
      m.addAttribute("error", "Enter the demo code shown below.");
      m.addAttribute("step", "verify");
      m.addAttribute("otp", settings.get("demo_otp", "123456"));
      return "auth/register";
    }
    session.setAttribute("otpVerified", true);
    m.addAttribute("step", "pin");
    return "auth/register";
  }

  @PostMapping("/register/pin")
  public String pin(@RequestParam String pin, HttpSession session) {
    Registration r = pending(session);
    if (!Boolean.TRUE.equals(session.getAttribute("otpVerified")))
      throw new PaymentException("Verify the demo code first.");
    User u = users.registerHashed(r.name(), r.mobile(), r.email(), r.hash(), pin);
    if (settings.welcome().signum() > 0)
      handlers
          .get(TransactionType.ADMIN_ADJUSTMENT)
          .process(
              new TransactionRequest(
                  TransactionType.ADMIN_ADJUSTMENT,
                  u.getId(),
                  accounts.system("Demo funding").getId(),
                  accounts.forUser(u.getId()).getId(),
                  settings.welcome(),
                  "Welcome balance",
                  "Welcome",
                  "WEB",
                  Map.of(),
                  "welcome-" + u.getId()));
    session.removeAttribute("registration");
    session.removeAttribute("otpVerified");
    return "redirect:/login?registered";
  }

  private Registration pending(HttpSession s) {
    if (!(s.getAttribute("registration") instanceof Registration r)
        || !(s.getAttribute("registrationAt") instanceof java.time.Instant at)
        || at.isBefore(java.time.Instant.now().minusSeconds(600)))
      throw new PaymentException("Registration expired. Start again.");
    return r;
  }
}
