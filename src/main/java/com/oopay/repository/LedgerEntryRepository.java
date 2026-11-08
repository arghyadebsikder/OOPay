package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface LedgerEntryRepository
    extends JpaRepository<LedgerEntry, UUID>, JpaSpecificationExecutor<LedgerEntry> {
  List<LedgerEntry> findByTransactionId(UUID id);

  List<LedgerEntry> findByAccountIdOrderByCreatedAtAsc(UUID id);
}
