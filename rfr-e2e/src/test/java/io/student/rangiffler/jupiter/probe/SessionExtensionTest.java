package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.ApiProfile;
import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.SessionExtension;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import static io.student.rangiffler.jupiter.probe.Probes.entries;
import static io.student.rangiffler.jupiter.probe.Probes.failure;
import static io.student.rangiffler.jupiter.probe.Probes.requiredEntry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@Tag("engine-probe")
@Tag("ui")
@DisplayName("SessionExtension")
class SessionExtensionTest {
  @Test
  @DisplayName("Гостевая сессия открывает отдельный контекст и закрывает его после теста")
  void guestSessionOpensAndClosesSecondContext() {
    var results = run(SessionGuest.class);
    results.testEvents().assertStatistics(stats -> stats.succeeded(2));
    var entries = entries(results);
    assertEquals("2", entries.get("contextsDuring"));
    assertEquals("1", entries.get("contextsAfter"));
  }

  @Test
  @DisplayName("Пользователь входит через UI, после теста закрывается контекст и удаляется аккаунт")
  void userSessionSignsInAndReleasesResources() {
    var results = run(SessionUser.class);
    results.testEvents().assertStatistics(stats -> stats.succeeded(2));
    assertEquals("true", entries(results).get("account"));
    assertResourcesReleased(results);
  }

  @Test
  @DisplayName("Сессия пользователя и @User TestUser получают разных пользователей")
  void sessionAndMainUserDiffer() {
    var results = run(SessionBesideMainUser.class);
    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    var entries = entries(results);
    assertNotEquals(requiredEntry(entries, "main"), requiredEntry(entries, "session"));
  }

  @Test
  @DisplayName("После падения теста закрывается контекст и удаляется аккаунт")
  void failedSessionReleasesResources() {
    var results = run(SessionFailing.class);
    assertEquals("Probe target fails on purpose", failure(results).getMessage());
    assertResourcesReleased(results);
  }

  @Test
  @DisplayName("UserSession без @User отклоняется без открытия контекста")
  void userSessionWithoutUserFailsTest() {
    var results = run(SessionUserWithoutUser.class);
    assertInstanceOf(ExtensionConfigurationException.class, failure(results));
    assertEquals("1", entries(results).get("contextsAfter"));
  }

  @Test
  @DisplayName("GuestSession с @User отклоняется без утечки контекста и аккаунта")
  void guestSessionWithUserFailsTest() {
    var results = run(SessionGuestWithUser.class);
    assertInstanceOf(ExtensionConfigurationException.class, failure(results));
    assertResourcesReleased(results);
  }

  @Test
  @DisplayName("SessionExtension над классом не открывает контекст тесту без @Session")
  void testWithoutSessionGetsNoContext() {
    var results = run(SessionAbsent.class);
    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    assertEquals("1", entries(results).get("contextsDuring"));
  }

  private void assertResourcesReleased(EngineExecutionResults results) {
    var entries = entries(results);
    assertEquals("1", entries.get("contextsAfter"));
    String username = requiredEntry(entries, "username");
    assertFalse(new AuthAccount(username, requiredEntry(entries, "password")).exists());
    assertFalse(new ApiProfile(username).exists());
  }

  private EngineExecutionResults run(Class<?> target) {
    ExecutorService thread = Executors.newSingleThreadExecutor();
    try {
      return thread.submit(() -> Probes.run(target)).get(3, TimeUnit.MINUTES);
    } catch (InterruptedException interruption) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while probe target " + target.getSimpleName() + " ran", interruption);
    } catch (ExecutionException | TimeoutException failure) {
      throw new IllegalStateException("Probe target " + target.getSimpleName() + " did not finish in its own thread", failure);
    } finally {
      thread.shutdownNow();
    }
  }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class SessionGuest {
  @Test
  @Order(1)
  void observe(TestReporter reporter, Page page, @Session GuestSession guest) {
    reporter.publishEntry("contextsDuring", String.valueOf(page.context().browser().contexts().size()));
    guest.landingPage().clickLogin();
  }

  @Test
  @Order(2)
  void afterwards(TestReporter reporter, Page page) {
    reporter.publishEntry("contextsAfter", String.valueOf(page.context().browser().contexts().size()));
  }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class SessionUser {
  @Test
  @Order(1)
  void observe(TestReporter reporter, @Session @User UserSession bob) {
    reporter.publishEntry(Map.of(
        "username", bob.user().username(),
        "password", bob.user().password(),
        "account", String.valueOf(new AuthAccount(bob.user().username(), bob.user().password()).exists())));
    bob.mainPage().checkThatMainElementsVisible();
  }

  @Test
  @Order(2)
  void afterwards(TestReporter reporter, Page page) {
    reporter.publishEntry("contextsAfter", String.valueOf(page.context().browser().contexts().size()));
  }
}

@UiTest
@ProbeTarget
final class SessionBesideMainUser {
  @Test
  void observe(TestReporter reporter, @User TestUser alice, @Session @User UserSession bob) {
    reporter.publishEntry(Map.of("main", alice.username(), "session", bob.user().username()));
  }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class SessionFailing {
  @Test
  @Order(1)
  void fail(TestReporter reporter, @Session @User UserSession bob) {
    reporter.publishEntry(Map.of("username", bob.user().username(), "password", bob.user().password()));
    throw new IllegalStateException("Probe target fails on purpose");
  }

  @Test
  @Order(2)
  void afterwards(TestReporter reporter, Page page) {
    reporter.publishEntry("contextsAfter", String.valueOf(page.context().browser().contexts().size()));
  }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class SessionUserWithoutUser {
  @Test
  @Order(1)
  void observe(@Session UserSession bob) {
  }

  @Test
  @Order(2)
  void afterwards(TestReporter reporter, Page page) {
    reporter.publishEntry("contextsAfter", String.valueOf(page.context().browser().contexts().size()));
  }
}

@UiTest
@ProbeTarget
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
final class SessionGuestWithUser {
  @Test
  @Order(1)
  @ExtendWith(UserExtensionTest.UserTakenByIndex.class)
  void observe(@Session @User GuestSession guest) {
  }

  @Test
  @Order(2)
  void afterwards(TestReporter reporter, Page page) {
    reporter.publishEntry("contextsAfter", String.valueOf(page.context().browser().contexts().size()));
  }
}

@UiTest
@ProbeTarget
@ExtendWith(SessionExtension.class)
final class SessionAbsent {
  @Test
  void observe(TestReporter reporter, Page page) {
    reporter.publishEntry("contextsDuring", String.valueOf(page.context().browser().contexts().size()));
  }
}
