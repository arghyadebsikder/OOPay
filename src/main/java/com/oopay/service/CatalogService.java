package com.oopay.service;

import com.oopay.domain.*;
import com.oopay.exception.PaymentException;
import com.oopay.repository.CatalogRepository;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {
  private final CatalogRepository repository;

  public CatalogService(CatalogRepository repository) {
    this.repository = repository;
  }

  public <T extends BaseEntity> List<T> all(Class<T> type) {
    return repository.all(type);
  }

  public <T extends BaseEntity> T get(Class<T> type, String id) {
    try {
      T value = repository.find(type, UUID.fromString(id));
      if (value == null) throw new IllegalArgumentException();
      return value;
    } catch (IllegalArgumentException e) {
      throw new PaymentException("Select a valid " + type.getSimpleName().toLowerCase() + ".");
    }
  }

  public List<Merchant> merchants(String query) {
    return all(Merchant.class).stream()
        .filter(Merchant::isActive)
        .filter(
            m ->
                (m.getName() + " " + m.getMerchantCode() + " " + m.getCategory())
                    .toLowerCase()
                    .contains(query.toLowerCase()))
        .toList();
  }

  public List<Institution> institutions(String query, String type) {
    return all(Institution.class).stream()
        .filter(Institution::isActive)
        .filter(
            i ->
                i.getName().toLowerCase().contains(query.toLowerCase())
                    && (type.isBlank() || i.getKind().equalsIgnoreCase(type)))
        .toList();
  }
}
