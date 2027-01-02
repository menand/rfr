package io.student.rangiffler.data.db;

import io.student.rangiffler.config.TestConfig;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.output.ValidateResult;
import org.flywaydb.core.api.pattern.ValidatePattern;

public final class Migrations {
  private final Databases database;
  private final Path location;

  public Migrations(Databases database) {
    this(database, switch (database) {
      case AUTH -> TestConfig.authMigrations();
      case API -> TestConfig.apiMigrations();
    });
  }

  public Migrations(Databases database, String location) {
    this(database, Path.of(location));
  }

  public Migrations(Databases database, Path location) {
    this.database = database;
    this.location = location;
  }

  public Optional<String> mismatch() {
    if (!Files.isDirectory(location)) {
      throw new IllegalStateException(
          "Migrations directory " + location.toAbsolutePath() + " of schema " + database.schema() + " does not exist");
    }
    Flyway flyway = flyway();
    ValidateResult result = flyway.validateWithResult();
    return result.validationSuccessful
        ? Optional.empty()
        : Optional.of(String.join(
            System.lineSeparator(),
            database.schema() + ": " + String.join("; ", problems(result)),
            "  local migrations: " + String.join(", ", scripts()),
            "  diverged migrations: " + String.join(", ", diverged(result, flyway.info().all()))));
  }

  public String version() {
    try {
      MigrationInfo current = flyway().info().current();
      return current == null ? "unavailable" : current.getVersion().toString();
    } catch (FlywayException failure) {
      System.getLogger(Migrations.class.getName()).log(System.Logger.Level.WARNING,
          "Cannot read migration version for " + database.schema() + ": " + failure.getMessage());
      return "unavailable";
    }
  }

  private Flyway flyway() {
    return Flyway.configure()
        .dataSource(database.dataSource())
        .schemas(database.schema())
        .locations("filesystem:" + location.toAbsolutePath())
        .baselineOnMigrate(true)
        .baselineVersion("0")
        .ignoreMigrationPatterns(new ValidatePattern[0])
        .load();
  }

  private List<String> scripts() {
    try (Stream<Path> files = Files.list(location)) {
      return files.map(file -> file.getFileName().toString()).sorted().toList();
    } catch (IOException ex) {
      throw new UncheckedIOException("Cannot list migrations in " + location.toAbsolutePath(), ex);
    }
  }

  private List<String> diverged(ValidateResult result, MigrationInfo[] infos) {
    return result.invalidMigrations.stream()
        .map(migration -> Arrays.stream(infos)
            .filter(info -> Optional.ofNullable(info.getVersion())
                .map(MigrationVersion::getVersion)
                .filter(migration.version::equals)
                .isPresent())
            .map(MigrationInfo::getScript)
            .findFirst()
            .orElse("version " + migration.version + " " + migration.description))
        .distinct()
        .toList();
  }

  private List<String> problems(ValidateResult result) {
    return Stream.concat(
            result.invalidMigrations.stream().map(migration -> migration.errorDetails),
            Stream.ofNullable(result.errorDetails))
        .filter(Objects::nonNull)
        .map(details -> details.errorMessage.lines().findFirst().orElse(String.valueOf(details.errorCode)))
        .distinct()
        .toList();
  }
}
