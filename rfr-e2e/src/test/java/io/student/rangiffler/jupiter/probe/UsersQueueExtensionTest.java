package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.StaticUser;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import static io.student.rangiffler.jupiter.probe.Probes.entries;
import static io.student.rangiffler.jupiter.probe.Probes.failure;
import static io.student.rangiffler.jupiter.probe.Probes.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("engine-probe")
@Execution(ExecutionMode.SAME_THREAD)
@DisplayName("UsersQueueExtension")
class UsersQueueExtensionTest {
  @Test
  @DisplayName("Четыре теста подряд проходят на пуле из трёх пользователей")
  void fourTestsReuseThreeUsers() {
    assertEquals(4, run(FourTests.class).testEvents().succeeded().count());
  }

  @Test
  @DisplayName("После падения теста сохраняется исходный состав пула")
  void failedTestReturnsUser() {
    Set<String> before = poolUsernames();

    EngineExecutionResults failure = run(Failing.class);
    assertEquals(1, failure.testEvents().failed().count());
    assertTrue(before.contains(entries(failure).get("username")));

    assertEquals(before, poolUsernames());
  }

  @Test
  @Timeout(10)
  @DisplayName("После таймаута четвёртого одновременного запроса сохраняется исходный состав пула")
  void exhaustedPoolTimesOutAndRecovers() {
    Set<String> before = poolUsernames();

    Throwable cause = failure(ExhaustedPool.class).getCause();
    assertInstanceOf(IllegalStateException.class, cause);
    assertTrue(cause.getMessage().contains("No static user available"));

    assertEquals(before, poolUsernames());
  }

  private static Set<String> poolUsernames() {
    EngineExecutionResults results = run(WholePool.class);
    assertEquals(1, results.testEvents().succeeded().count());
    Set<String> usernames = Set.copyOf(entries(results).values());
    assertEquals(3, usernames.size());
    return usernames;
  }

  @ProbeTarget
  @Execution(ExecutionMode.SAME_THREAD)
  static final class FourTests {
    @RepeatedTest(4)
    void borrow(@StaticUser TestUser user) {
      assertNotNull(user);
    }
  }

  @ProbeTarget
  static final class Failing {
    @Test
    void fail(TestReporter reporter, @StaticUser TestUser user) {
      reporter.publishEntry("username", user.username());
      throw new IllegalStateException("Probe target fails on purpose");
    }
  }

  @ProbeTarget
  static final class ExhaustedPool {
    @Test
    void borrow(@StaticUser TestUser first, @StaticUser TestUser second,
                @StaticUser TestUser third, @StaticUser TestUser fourth) {
    }
  }

  @ProbeTarget
  static final class WholePool {
    @Test
    void borrow(TestReporter reporter, @StaticUser TestUser first, @StaticUser TestUser second,
                @StaticUser TestUser third) {
      reporter.publishEntry(Map.of("first", first.username(), "second", second.username(), "third", third.username()));
    }
  }
}
