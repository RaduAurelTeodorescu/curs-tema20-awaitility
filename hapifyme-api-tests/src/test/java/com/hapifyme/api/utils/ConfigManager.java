package com.hapifyme.api.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigManager {
  private static final Properties PROPS = new Properties();

  static {
    try (InputStream is = ConfigManager.class.getClassLoader().getResourceAsStream("test.properties")) {
      if (is != null) {
        PROPS.load(is);
      }
    } catch (IOException e) {
      throw new RuntimeException("Failed to load test.properties", e);
    }
  }

  private ConfigManager() {}

  public static String getBaseUrl() {
    return PROPS.getProperty("baseUrl", "https://test.hapifyme.com/api");
  }
}
