package com.oopay.config;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component("oopayRequestContextFilter")
public class RequestContextFilter extends OncePerRequestFilter {
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String id = UUID.randomUUID().toString().substring(0, 12);
    MDC.put("requestId", id);
    MDC.put("userId", req.getRemoteUser() == null ? "anonymous" : req.getRemoteUser());
    req.setAttribute("requestId", id);
    res.setHeader("X-Request-ID", id);
    try {
      chain.doFilter(req, res);
    } finally {
      MDC.clear();
    }
  }
}
