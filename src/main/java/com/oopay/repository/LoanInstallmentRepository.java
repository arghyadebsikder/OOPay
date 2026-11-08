package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface LoanInstallmentRepository
    extends JpaRepository<LoanInstallment, UUID>, JpaSpecificationExecutor<LoanInstallment> {
  List<LoanInstallment> findByLoanIdOrderByNumber(UUID loanId);
}
