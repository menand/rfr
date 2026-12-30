package io.student.rangiffler.jupiter.probe;

import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.FileSystemResultsWriter;
import io.student.rangiffler.session.fixture.AllureSessionFixture;
import io.student.rangiffler.session.fixture.SessionFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AllureSessionFixtureTest {
  @Test
  void rejectedLoginIsReportedAndClosedInItsOwnScope(@TempDir Path results) throws IOException {
    AllureLifecycle lifecycle = new AllureLifecycle(new FileSystemResultsWriter(results));
    AllureExternalKey scope = AllureExternalKey.random(getClass());
    lifecycle.registerScope(scope);
    lifecycle.addTestToScope(scope, "session-test");
    AssertionError rejected = new AssertionError("Login rejected");
    SessionFixture<String> origin = new SessionFixture<>() {
      private String state = "opening";

      @Override
      public String session() {
        return state;
      }

      @Override
      public void create() {
        throw rejected;
      }

      @Override
      public void close() {
        state = "closed";
      }
    };
    try (var fixture = new AllureSessionFixture<>(origin, "guest", scope, lifecycle)) {
      assertSame(rejected, assertThrows(AssertionError.class, fixture::create));
      assertTrue(lifecycle.getCurrentExecutableKey().isEmpty());
    }
    assertEquals("closed", origin.session());
    lifecycle.writeScope(scope);
    try (var files = Files.list(results)) {
      var container = JsonMapper.builder().build().readTree(files.findFirst().orElseThrow().toFile());
      assertEquals("session-test", container.at("/children/0").asString());
      assertEquals("Открыть сессию guest", container.at("/befores/0/name").asString());
      assertEquals("failed", container.at("/befores/0/status").asString());
      assertTrue(container.at("/befores/0/statusDetails/message").asString().contains("Login rejected"));
      assertEquals("Закрыть сессию guest", container.at("/afters/0/name").asString());
      assertEquals("passed", container.at("/afters/0/status").asString());
    }
  }
}
