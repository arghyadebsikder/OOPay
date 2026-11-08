package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface MerchantRepository
    extends JpaRepository<Merchant, UUID>, JpaSpecificationExecutor<Merchant> {}
