package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface LoginHistoryRepository
    extends JpaRepository<LoginHistory, UUID>, JpaSpecificationExecutor<LoginHistory> {
  List<LoginHistory> findTop10ByUserIdOrderByCreatedAtDesc(UUID userId);
}
