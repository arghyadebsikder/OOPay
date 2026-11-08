package com.oopay.web;

import com.oopay.domain.*;
import com.oopay.service.*;
import jakarta.servlet.http.*;
import java.util.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice(annotations = Controller.class)
public class ViewModelAdvice {
  private final UserService users;
  private final AccountService accounts;
  private final ProfileService profile;
  private final SettingsService settings;
  @org.springframework.beans.factory.annotation.Value("${oopay.google.enabled:false}")
  private boolean googleEnabled;

  public ViewModelAdvice(
      UserService users,
      AccountService accounts,
      ProfileService profile,
      SettingsService settings) {
    this.users = users;
    this.accounts = accounts;
    this.profile = profile;
    this.settings = settings;
  }

  @ModelAttribute
  public void common(Model m, HttpServletRequest request) {
    m.addAttribute("path", request.getRequestURI());
    m.addAttribute("googleEnabled", googleEnabled);
    var query = new org.springframework.util.LinkedMultiValueMap<String, String>();
    request.getParameterMap().forEach((key, values) -> {
      if (!"page".equals(key)) query.put(key, java.util.Arrays.asList(values));
    });
    String pageBase = org.springframework.web.util.UriComponentsBuilder.fromPath(request.getRequestURI())
        .queryParams(query).build().encode().toUriString();
    m.addAttribute("pageBaseUrl", pageBase + (query.isEmpty() ? "?" : "&") + "page=");
    m.addAttribute("pageTitle", "Your everyday, made easier");
    m.addAttribute("demoLabel", settings.get("demo_label", "Demo"));
    m.addAttribute("types", TransactionType.values());
    m.addAttribute("isAdmin", false);
    m.addAttribute("isStaff", false);
    m.addAttribute("unread", 0);
    users
        .optionalCurrent()
        .ifPresent(
            u -> {
              m.addAttribute("viewer", u);
              m.addAttribute("isAdmin", "ADMIN".equals(u.getRole()));
              m.addAttribute("isStaff", "ADMIN".equals(u.getRole()));
              m.addAttribute("unread", profile.unread(u.getId()));
              m.addAttribute("wallet", accounts.forUser(u.getId()));
              HttpSession session = request.getSession(false);
              if (session != null)
                session.setMaxInactiveInterval(
                    Integer.parseInt(settings.get("session_timeout", "10")) * 60);
            });
    m.addAttribute("sessionSeconds", Integer.parseInt(settings.get("session_timeout", "10")) * 60);
  }
}
