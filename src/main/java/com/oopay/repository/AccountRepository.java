package com.oopay.repository;

import com.oopay.domain.Account;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface AccountRepository extends JpaRepository<Account, UUID> {
  @Query("select a.id from Account a where a.name=:name")
  Optional<UUID> findIdByName(String name);

  Optional<Account> findByUserId(UUID id);

  Optional<Account> findByAccountNo(String number);

  Optional<Account> findByName(String name);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select a from Account a where a.id = :id")
  Optional<Account> lockById(UUID id);
}
