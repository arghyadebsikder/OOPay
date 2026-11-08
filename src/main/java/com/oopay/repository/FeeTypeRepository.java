package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface FeeTypeRepository
    extends JpaRepository<FeeType, UUID>, JpaSpecificationExecutor<FeeType> {}
