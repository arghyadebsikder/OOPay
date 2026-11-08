package com.oopay.service;

import com.oopay.domain.Operator;

public interface OperatorDetector {
  Operator detect(String mobile);
}
