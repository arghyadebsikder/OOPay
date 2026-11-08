package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface LoanRepository extends JpaRepository<Loan, UUID>, JpaSpecificationExecutor<Loan> {
  List<Loan> findByUserIdOrderByCreatedAtDesc(UUID userId);

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @Query("select l from Loan l where l.id=:id")
  Optional<Loan> lockById(UUID id);
}
