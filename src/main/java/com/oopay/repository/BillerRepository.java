package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface BillerRepository
    extends JpaRepository<Biller, UUID>, JpaSpecificationExecutor<Biller> {}
