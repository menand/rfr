package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.db.Databases;
import io.student.rangiffler.data.db.Migrations;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class AllureEnvironmentExtension implements SuiteExtension {
  @Override
  public void afterSuite(ExtensionContext context) {
    Path directory = Path.of(context.getConfigurationParameter("allure.results.directory")
        .orElse("build/allure-results"));
    Properties environment = new Properties();
    environment.setProperty("frontUrl", TestConfig.frontUrl());
    environment.setProperty("authUrl", TestConfig.authUrl());
    environment.setProperty("apiUrl", TestConfig.apiUrl());
    environment.setProperty("browser", TestConfig.browser());
    environment.setProperty("headless", Boolean.toString(TestConfig.headless()));
    environment.setProperty("commit", TestConfig.commit());
    for (Databases database : Databases.values()) {
      environment.setProperty(database.schema(), new Migrations(database).version());
    }
    try {
      Files.createDirectories(directory);
      try (var output = Files.newOutputStream(directory.resolve("environment.properties"))) {
        environment.store(output, null);
      }
    } catch (IOException failure) {
      throw new UncheckedIOException("Cannot write Allure environment to " + directory, failure);
    }
  }
}
