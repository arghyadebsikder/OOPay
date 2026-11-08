package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ChargeRuleRepository
    extends JpaRepository<ChargeRule, UUID>, JpaSpecificationExecutor<ChargeRule> {
  Optional<ChargeRule> findByTrxType(TransactionType type);
}
