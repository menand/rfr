package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import static io.student.rangiffler.jupiter.probe.Probes.failure;
import static io.student.rangiffler.jupiter.probe.Probes.runInOwnThread;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("engine-probe")
@Tag("ui")
@DisplayName("GqlStubsExtension")
class GqlStubsExtensionTest {
  @Test
  @DisplayName("Два параметра GqlStubs в основном контексте запрещены")
  void twoMainStubsFailTest() {
    assertInstanceOf(ParameterResolutionException.class, failure(runInOwnThread(TwoMainStubs.class)));
  }

  @Test
  @DisplayName("Ошибка второго GqlStubs подсказывает, как включить стабы сессии")
  void twoMainStubsPointToSessionStubs() {
    Throwable error = failure(runInOwnThread(TwoMainStubs.class));
    assertTrue(error.getMessage().contains("@Session(useStubs = true)"), error::getMessage);
  }

  @Test
  @DisplayName("Стабы есть только у сессии с useStubs")
  void sessionStubsFollowUseStubs() {
    assertTargetSucceeds(SessionStubs.class);
  }

  @Test
  @DisplayName("Зарегистрированные стабы обоих контекстов закрываются без ошибок")
  void stubsOfBothContextsCloseCleanly() {
    assertTargetSucceeds(BothContextsWithStubs.class);
  }

  private void assertTargetSucceeds(Class<?> target) {
    var results = runInOwnThread(target);
    if (results.testEvents().failed().count() > 0) {
      throw new AssertionError(target.getSimpleName(), failure(results));
    }
    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
  }
}

@UiTest
@ProbeTarget
final class TwoMainStubs {
  @Test
  void observe(GqlStubs first, GqlStubs second) {
  }
}

@UiTest
@ProbeTarget
final class SessionStubs {
  @Test
  void observe(@Session GuestSession plain, @Session(useStubs = true) GuestSession stubbed) {
    assertTrue(plain.stubs().isEmpty());
    assertTrue(stubbed.stubs().isPresent());
  }
}

@UiTest
@ProbeTarget
final class BothContextsWithStubs {
  @Test
  void observe(GqlStubs main, @Session(useStubs = true) GuestSession guest) {
    main.hold("GetFriends");
    guest.stubs().orElseThrow().hold("GetFriends");
  }
}
