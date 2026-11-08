package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface EducationPaymentRepository
    extends JpaRepository<EducationPayment, UUID>, JpaSpecificationExecutor<EducationPayment> {}
