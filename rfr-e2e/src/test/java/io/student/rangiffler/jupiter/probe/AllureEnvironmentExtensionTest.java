package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.db.Databases;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.AllureEnvironmentExtension;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.testkit.engine.EngineTestKit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Tag("engine-probe")
class AllureEnvironmentExtensionTest {
  @Test
  void environmentHasAllKeys(@TempDir Path dir) throws IOException {
    var results = EngineTestKit.engine("junit-jupiter")
        .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
        .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
        .configurationParameter("allure.results.directory", dir.toString())
        .selectors(selectClass(Empty.class))
        .execute();
    assertEquals(1, results.testEvents().succeeded().count());

    Properties environment = new Properties();
    try (var input = Files.newInputStream(dir.resolve("environment.properties"))) {
      environment.load(input);
    }
    assertEquals(TestConfig.frontUrl(), environment.getProperty("frontUrl"));
    assertEquals(TestConfig.authUrl(), environment.getProperty("authUrl"));
    assertEquals(TestConfig.apiUrl(), environment.getProperty("apiUrl"));
    assertEquals(TestConfig.browser(), environment.getProperty("browser"));
    assertEquals(Boolean.toString(TestConfig.headless()), environment.getProperty("headless"));
    assertEquals(TestConfig.commit(), environment.getProperty("commit"));
    for (Databases database : Databases.values()) {
      assertEquals("unavailable", environment.getProperty(database.schema()), database.schema());
    }
  }

  static final class IsolatedEnvironment implements BeforeAllCallback {
    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
      new AllureEnvironmentExtension().beforeAll(context);
    }
  }

  @ProbeTarget
  @ExtendWith(IsolatedEnvironment.class)
  static final class Empty {
    @Test
    void observe() {
    }
  }
}
