package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OperatorRepository
    extends JpaRepository<Operator, UUID>, JpaSpecificationExecutor<Operator> {}
