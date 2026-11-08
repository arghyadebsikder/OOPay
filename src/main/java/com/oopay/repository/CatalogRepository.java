package com.oopay.repository;

import com.oopay.domain.BaseEntity;
import jakarta.persistence.*;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogRepository {
  @PersistenceContext private EntityManager em;

  public <T extends BaseEntity> List<T> all(Class<T> type) {
    return em.createQuery("select e from " + type.getSimpleName() + " e order by e.createdAt", type)
        .getResultList();
  }

  public <T extends BaseEntity> T find(Class<T> type, UUID id) {
    return em.find(type, id);
  }

  public <T extends BaseEntity> T save(T entity) {
    return em.merge(entity);
  }

  public void flush() {
    em.flush();
  }
}
