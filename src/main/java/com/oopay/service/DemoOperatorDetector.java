package com.oopay.service;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.OperatorRepository;
import org.springframework.stereotype.Service;

@Service
public class DemoOperatorDetector implements OperatorDetector {
  private final OperatorRepository operators;

  public DemoOperatorDetector(OperatorRepository operators) {
    this.operators = operators;
  }

  public Operator detect(String mobile) {
    new MobileNumber(mobile);
    return operators.findAll().stream()
        .filter(
            o ->
                java.util.Arrays.asList(o.getPrefixes().split(","))
                    .contains(mobile.substring(0, 3)))
        .findFirst()
        .orElseThrow(() -> new PaymentException("Choose a supported mobile operator."));
  }
}
