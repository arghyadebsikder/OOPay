package com.oopay.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "app_settings")
public class AppSetting extends BaseEntity {
  private String settingKey;

  public String getSettingKey() {
    return settingKey;
  }

  public void setSettingKey(String value) {
    this.settingKey = value;
  }

  @Column(length = 2048)
  private String settingValue;

  public String getSettingValue() {
    return settingValue;
  }

  public void setSettingValue(String value) {
    this.settingValue = value;
  }
}
