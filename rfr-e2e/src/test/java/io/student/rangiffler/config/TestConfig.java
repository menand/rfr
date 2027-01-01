package io.student.rangiffler.config;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;

public final class TestConfig {
  private TestConfig() {
  }

  public static String commit() {
    return value("commit", "unknown");
  }

  public static String frontUrl() {
    return value("frontUrl", "http://localhost:3001");
  }

  public static String authUrl() {
    return value("authUrl", "http://localhost:9001");
  }

  public static String apiUrl() {
    return value("apiUrl", "http://localhost:8081");
  }

  private static String dbUrl() {
    return value("dbUrl", "jdbc:mysql://localhost:3306");
  }

  public static String dbUrl(String schema) {
    return dbUrl() + "/" + schema + "?serverTimezone=UTC";
  }

  public static URI dbAddress() {
    return URI.create(dbUrl().replaceFirst("^jdbc:", ""));
  }

  public static boolean standCheck() {
    return Boolean.parseBoolean(value("standCheck", "true"));
  }

  public static Duration standTimeout() {
    return Duration.ofSeconds(Long.parseLong(value("standTimeout", "180")));
  }

  public static String dbUser() {
    return value("dbUser", "root");
  }

  public static String dbPassword() {
    return value("dbPassword", "secret");
  }

  public static boolean migrationCheck() {
    return Boolean.parseBoolean(value("migrationCheck", "false"));
  }

  public static String authMigrations() {
    return value("authMigrations", "../rfr-auth/src/main/resources/db/migration/rangiffler-auth");
  }

  public static String apiMigrations() {
    return value("apiMigrations", "../rfr-api/src/main/resources/db/migration/rangiffler-api");
  }

  public static String browser() {
    return value("browser", "chromium");
  }

  public static Path screenshotDir() {
    return Path.of(value("screenshotDir", "src/test/resources/screenshots"));
  }

  public static boolean updateScreenshots() {
    return Boolean.parseBoolean(value("updateScreenshots", "false"));
  }

  public static boolean headless() {
    return Boolean.parseBoolean(value("headless", "true"));
  }

  public static int viewportWidth() {
    return Integer.parseInt(value("viewportWidth", "1920"));
  }

  public static int viewportHeight() {
    return Integer.parseInt(value("viewportHeight", "1080"));
  }

  public static Duration actionTimeout() {
    return Duration.ofSeconds(Long.parseLong(value("actionTimeout", "5")));
  }

  public static Duration navigationTimeout() {
    return Duration.ofSeconds(Long.parseLong(value("navigationTimeout", "30")));
  }

  static String value(String key, String fallback) {
    String property = System.getProperty("rfr." + key);
    if (property != null && !property.isBlank()) {
      return property;
    }
    String variable = System.getenv("RFR_" + key.replaceAll("([A-Z])", "_$1").toUpperCase(Locale.ROOT));
    if (variable != null && !variable.isBlank()) {
      return variable;
    }
    return fallback;
  }
}
