package io.student.rangiffler.jupiter.extension;

import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.stand.HttpService;
import io.student.rangiffler.stand.Stand;
import io.student.rangiffler.stand.TcpService;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class StandReadinessExtension implements SuiteExtension {
  private final boolean enabled;
  private final Set<String> tags;
  private final Stand stand;

  public StandReadinessExtension() {
    this(
        TestConfig.standCheck(),
        Set.of("ui", "api"),
        new Stand(
            List.of(
                new TcpService("MySQL", "docker compose up -d --wait", TestConfig.dbAddress()),
                new HttpService(
                    "rfr-auth",
                    "./gradlew runAll",
                    URI.create(TestConfig.authUrl() + "/.well-known/openid-configuration")),
                new HttpService(
                    "rfr-api",
                    "./gradlew runAll",
                    HttpRequest.newBuilder(URI.create(TestConfig.apiUrl() + "/graphql"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"query\":\"{__typename}\"}"))
                        .build(),
                    status -> true),
                new HttpService("rfr-gql-client", "cd rfr-gql-client && npm run dev", URI.create(TestConfig.frontUrl()))),
            TestConfig.standTimeout(),
            Duration.ofSeconds(2)));
  }

  public StandReadinessExtension(boolean enabled, Set<String> tags, Stand stand) {
    this.enabled = enabled;
    this.tags = tags;
    this.stand = stand;
  }

  @Override
  public void beforeAll(ExtensionContext context) throws Exception {
    if (context.getTags().stream().anyMatch(tags::contains)) {
      SuiteExtension.super.beforeAll(context);
    }
  }

  @Override
  public void beforeSuite(ExtensionContext context) {
    if (enabled) {
      stand.await();
    }
  }
}
