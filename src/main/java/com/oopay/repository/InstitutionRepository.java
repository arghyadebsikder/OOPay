package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface InstitutionRepository
    extends JpaRepository<Institution, UUID>, JpaSpecificationExecutor<Institution> {}
