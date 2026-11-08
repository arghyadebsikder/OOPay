package com.oopay.service;

import com.oopay.domain.AppSetting;
import com.oopay.repository.AppSettingRepository;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SettingsService {
  private final AppSettingRepository repository;

  public SettingsService(AppSettingRepository repository) {
    this.repository = repository;
  }

  public String get(String key, String fallback) {
    return repository.findBySettingKey(key).map(AppSetting::getSettingValue).orElse(fallback);
  }

  public BigDecimal welcome() {
    return new BigDecimal(get("welcome_balance", "1000.00"));
  }

  public boolean maintenance() {
    return Boolean.parseBoolean(get("maintenance", "false"));
  }

  public List<AppSetting> all() {
    return repository.findAll();
  }

  @Transactional
  public void set(String key, String value) {
    AppSetting s = repository.findBySettingKey(key).orElseGet(AppSetting::new);
    s.setSettingKey(key);
    s.setSettingValue(value);
    repository.save(s);
  }
}
