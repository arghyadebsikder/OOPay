package com.oopay.web;

import com.oopay.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice
public class GlobalExceptionHandler {
  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(Exception.class)
  public Object handle(Exception e, HttpServletRequest request) {
    int status =
        e instanceof org.springframework.security.access.AccessDeniedException
            ? 403
            : e instanceof PaymentException
                ? 422
                : e instanceof IllegalArgumentException
                        || e
                            instanceof
                            org.springframework.web.bind.MissingServletRequestParameterException
                    ? 400
                    : e instanceof org.springframework.dao.DataIntegrityViolationException
                        ? 409
                        : 500;
    String message =
        status == 500
            ? "We couldn't complete that request. Please try again."
            : status == 403
                ? "You don't have access to this page."
                : status == 409
                    ? "That record already exists or changed. Refresh and try again."
                    : e.getMessage();
    if (status >= 500) LOG.error("Request failed", e);
    else LOG.warn("Request rejected: {}", message);
    if (request.getRequestURI().startsWith("/api/"))
      return ResponseEntity.status(status).body(ApiResponse.error(message, "HTTP_" + status));
    ModelAndView view = new ModelAndView("error");
    view.setStatus(HttpStatus.valueOf(status));
    view.addObject("error", message);
    view.addObject("reference", request.getAttribute("requestId"));
    view.addObject("status", status);
    return view;
  }
}
