package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BillPaymentRepository
    extends JpaRepository<BillPayment, UUID>, JpaSpecificationExecutor<BillPayment> {}
