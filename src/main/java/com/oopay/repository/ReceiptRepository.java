package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ReceiptRepository
    extends JpaRepository<Receipt, UUID>, JpaSpecificationExecutor<Receipt> {
  Optional<Receipt> findByReceiptNo(String receiptNo);

  Optional<Receipt> findByTransactionId(UUID transactionId);
}
