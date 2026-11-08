package com.oopay.repository;

import com.oopay.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface AppSettingRepository
    extends JpaRepository<AppSetting, UUID>, JpaSpecificationExecutor<AppSetting> {
  Optional<AppSetting> findBySettingKey(String key);
}
