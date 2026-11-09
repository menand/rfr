package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Tag("engine-probe")
@DisplayName("GqlStubsExtension")
class GqlStubsExtensionTest {
  @Test
  @DisplayName("Два параметра GqlStubs валят тест ParameterResolutionException")
  void twoMainStubsFailTest() {
    assertInstanceOf(ParameterResolutionException.class, failure(StubsTwiceInMainContext.class),
        "Test with two GqlStubs parameters did not fail with ParameterResolutionException");
  }

  @Test
  @DisplayName("Ошибка о двух GqlStubs подсказывает @Session(useStubs = true)")
  void twoMainStubsPointToSessionStubs() {
    String message = failure(StubsTwiceInMainContext.class).getMessage();
    assertTrue(message.contains("@Session(useStubs = true)"),
        "Error about two GqlStubs parameters does not point to @Session(useStubs = true): " + message);
  }

  @Test
  @DisplayName("Сессия без useStubs получает пустые stubs, с useStubs — непустые")
  void sessionStubsFollowUseStubs() {
    Map<String, String> entries = runAndReturnEntries(StubsOfSessions.class);
    assertAll("Session stubs do not follow @Session(useStubs)",
        () -> assertEquals("false", entries.get("plain"), "Session without useStubs got stubs"),
        () -> assertEquals("true", entries.get("stubbed"), "Session with useStubs = true got no stubs"));
  }

  @Test
  @DisplayName("Тест со стабами в основном контексте и в сессии заканчивается без ошибок закрытия")
  void stubsOfBothContextsCloseCleanly() {
    EngineExecutionResults results = run(StubsInBothContexts.class);
    assertAll("Test with stubs in the main context and in the session did not finish cleanly",
        () -> assertEquals(1L, results.testEvents().succeeded().count(),
            "Test with stubs in both contexts did not succeed"),
        () -> assertEquals(0L, results.testEvents().failed().count(),
            "Closing stubs of both contexts failed the test"));
  }

  private EngineExecutionResults run(Class<?> target) {
    ExecutorService thread = Executors.newSingleThreadExecutor();
    try {
      return thread.submit(() -> EngineTestKit.engine("junit-jupiter")
          .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
          .selectors(selectClass(target))
          .execute()).get(3, TimeUnit.MINUTES);
    } catch (InterruptedException interruption) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while probe target " + target.getSimpleName() + " ran", interruption);
    } catch (ExecutionException | TimeoutException failure) {
      throw new IllegalStateException("Probe target " + target.getSimpleName() + " did not finish in its own thread", failure);
    } finally {
      thread.shutdownNow();
    }
  }

  private Map<String, String> runAndReturnEntries(Class<?> target) {
    Map<String, String> entries = new HashMap<>();
    run(target).allEvents().reportingEntryPublished().stream()
        .map(event -> event.getRequiredPayload(ReportEntry.class))
        .forEach(entry -> entries.putAll(entry.getKeyValuePairs()));
    return entries;
  }

  private Throwable failure(Class<?> target) {
    return run(target).testEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class))
        .flatMap(result -> result.getThrowable().stream())
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Probe target " + target.getSimpleName() + " did not fail"));
  }
}

@UiTest
@ProbeTarget
final class StubsTwiceInMainContext {
  @Test
  void observe(GqlStubs first, GqlStubs second) {
  }
}

@UiTest
@ProbeTarget
final class StubsOfSessions {
  @Test
  void observe(TestReporter reporter, @Session GuestSession plain, @Session(useStubs = true) GuestSession stubbed) {
    reporter.publishEntry(Map.of(
        "plain", String.valueOf(plain.stubs().isPresent()),
        "stubbed", String.valueOf(stubbed.stubs().isPresent())));
  }
}

@UiTest
@ProbeTarget
final class StubsInBothContexts {
  @Test
  void observe(GqlStubs stubs, @Session(useStubs = true) GuestSession guest) {
    stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
    guest.stubs().orElseThrow().shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
  }
}
