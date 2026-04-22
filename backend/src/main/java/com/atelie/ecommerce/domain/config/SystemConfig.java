package com.atelie.ecommerce.domain.config;

public class SystemConfig {

 private final String configKey;
 private final String configValue;

 public SystemConfig(String configKey, String configValue) {
  this.configKey = configKey;
  this.configValue = configValue;
 }

 public String configKey() {
  return configKey;
 }

 public String value() {
  return configValue;
 }
}
