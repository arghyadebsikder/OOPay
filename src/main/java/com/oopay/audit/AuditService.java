package com.oopay.audit;

import com.oopay.domain.*;
import com.oopay.repository.*;
import java.util.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.context.request.*;

@Service
public class AuditService {
  private final AuditLogRepository logs;
  private final UserRepository users;

  public AuditService(AuditLogRepository logs, UserRepository users) {
    this.logs = logs;
    this.users = users;
  }

  @Transactional
  public void log(
      String category,
      String action,
      String entity,
      String entityId,
      String result,
      Map<String, String> details) {
    AuditLog log = new AuditLog();
    log.setCategory(category);
    log.setAction(action);
    log.setEntityType(entity);
    log.setEntityId(entityId);
    log.setResult(result);
    var auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null)
      users
          .findByMobile(auth.getName())
          .ifPresent(
              u -> {
                log.setActorUserId(u.getId());
                log.setActorRole(u.getRole());
              });
    if (log.getActorRole() == null) log.setActorRole("SYSTEM");
    if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
      log.setIp(attrs.getRequest().getRemoteAddr());
      log.setUserAgent(truncate(attrs.getRequest().getHeader("User-Agent")));
    }
    Map<String, String> safe = new LinkedHashMap<>();
    details.forEach(
        (k, v) -> {
          if (!k.toLowerCase().matches(".*(password|pin|token|secret).*"))
            safe.put(k, v == null ? "" : v.replaceAll("01[0-9]{9}", "01*********"));
        });
    log.setDetails(safe);
    logs.save(log);
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void failure(String category, String action, String entity, String id, String message) {
    log(category, action, entity, id, "FAILED", Map.of("reason", message));
  }

  private String truncate(String s) {
    return s == null ? "" : s.substring(0, Math.min(s.length(), 2000));
  }
}
