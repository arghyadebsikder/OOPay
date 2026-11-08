package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface PaymentTransactionRepository
    extends JpaRepository<PaymentTransaction, UUID>, JpaSpecificationExecutor<PaymentTransaction> {
  Optional<PaymentTransaction> findByTrxId(String trxId);

  Optional<PaymentTransaction> findByIdempotencyKey(String key);

  List<PaymentTransaction> findByFromAccountIdOrToAccountIdOrderByCreatedAtDesc(UUID from, UUID to);
}
