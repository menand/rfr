package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.ui.page.LandingPage;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineTestKit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Tag("engine-probe")
@DisplayName("ThemeExtension")
class ThemeExtensionTest {
  private static final String DARK = "dark rgb(15, 21, 19) prefers-dark";
  private static final String LIGHT = "light rgb(244, 246, 245) prefers-light";

  @Test
  @DisplayName("@Theme(DARK) на методе показывает гостевую страницу в тёмной теме")
  void darkThemeOnMethodRendersDarkPage() {
    assertEquals(DARK, look(ThemeOnMethod.class, "main"),
        "Guest page of a test with @Theme(DARK) on the method was not dark");
  }

  @Test
  @DisplayName("@Theme метода сильнее @Theme класса")
  void methodThemeOverridesClassTheme() {
    assertEquals(LIGHT, look(ThemeOnMethodOverClass.class, "main"),
        "@Theme(LIGHT) on the method did not override @Theme(DARK) on the class");
  }

  @Test
  @DisplayName("Без @Theme гостевая страница светлая")
  void pageWithoutThemeIsLight() {
    assertEquals(LIGHT, look(ThemeAbsent.class, "main"),
        "Guest page of a test without @Theme was not light");
  }

  @Test
  @DisplayName("@Theme внешнего класса действует во вложенном классе")
  void outerClassThemeReachesNestedClass() {
    assertEquals(DARK, look(ThemeOnOuterClass.class, "nested"),
        "@Theme(DARK) on the outer class did not reach the test of the nested class");
  }

  @Test
  @DisplayName("@Theme действует и на контекст @Session")
  void themeReachesSessionContext() {
    assertEquals(DARK, look(ThemeWithSession.class, "session"),
        "Guest session of a test with @Theme(DARK) did not show a dark page");
  }

  @Test
  @DisplayName("@Theme действует и на новую страницу основного контекста")
  void themeReachesNewPageOfMainContext() {
    assertEquals(DARK, look(ThemeOnNewPage.class, "main"),
        "New page of the main context in a test with @Theme(DARK) was not fully dark");
  }

  @Test
  @DisplayName("@Theme не открывает страницу основного контекста тесту только с @Session")
  void themeOpensNoPageForSessionOnlyTest() {
    assertEquals("0", look(ThemeWithSessionOnly.class, "pages"),
        "@Theme opened a page in the main context of a test that only uses @Session");
  }

  private String look(Class<?> target, String key) {
    Map<String, String> entries = new HashMap<>();
    ExecutorService thread = Executors.newSingleThreadExecutor();
    try {
      thread.submit(() -> EngineTestKit.engine("junit-jupiter")
              .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
              .selectors(selectClass(target))
              .execute())
          .get(3, TimeUnit.MINUTES)
          .allEvents().reportingEntryPublished().stream()
          .map(event -> event.getRequiredPayload(ReportEntry.class))
          .forEach(entry -> entries.putAll(entry.getKeyValuePairs()));
    } catch (InterruptedException interruption) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while probe target " + target.getSimpleName() + " ran", interruption);
    } catch (ExecutionException | TimeoutException failure) {
      throw new IllegalStateException("Probe target " + target.getSimpleName() + " did not finish in its own thread", failure);
    } finally {
      thread.shutdownNow();
    }
    if (!entries.containsKey(key)) {
      throw new IllegalStateException("Probe target " + target.getSimpleName() + " did not publish " + key);
    }
    return entries.get(key);
  }

  static String theme(Page page) {
    page.waitForFunction("() => document.documentElement.classList.length > 0");
    return (String) page.evaluate("() => [document.documentElement.className,"
        + " getComputedStyle(document.body).backgroundColor,"
        + " matchMedia('(prefers-color-scheme: dark)').matches ? 'prefers-dark' : 'prefers-light'].join(' ')");
  }
}

@UiTest
@ProbeTarget
final class ThemeOnMethod {
  @Test
  @Theme(Theme.Mode.DARK)
  void observe(TestReporter reporter, Page page) {
    new LandingPage(page).open();
    reporter.publishEntry("main", ThemeExtensionTest.theme(page));
  }
}

@UiTest
@ProbeTarget
@Theme(Theme.Mode.DARK)
final class ThemeOnMethodOverClass {
  @Test
  @Theme(Theme.Mode.LIGHT)
  void observe(TestReporter reporter, Page page) {
    new LandingPage(page).open();
    reporter.publishEntry("main", ThemeExtensionTest.theme(page));
  }
}

@UiTest
@ProbeTarget
final class ThemeAbsent {
  @Test
  void observe(TestReporter reporter, Page page) {
    new LandingPage(page).open();
    reporter.publishEntry("main", ThemeExtensionTest.theme(page));
  }
}

@UiTest
@ProbeTarget
@Theme(Theme.Mode.DARK)
final class ThemeOnOuterClass {
  @Nested
  final class Inner {
    @Test
    void observe(TestReporter reporter, Page page) {
      new LandingPage(page).open();
      reporter.publishEntry("nested", ThemeExtensionTest.theme(page));
    }
  }
}

@UiTest
@ProbeTarget
final class ThemeWithSession {
  @Test
  @Theme(Theme.Mode.DARK)
  void observe(TestReporter reporter, Page page, @Session GuestSession guest) {
    guest.landingPage().open();
    BrowserContext session = page.context().browser().contexts().stream()
        .filter(context -> context != page.context())
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Guest session did not open its own browser context"));
    reporter.publishEntry("session", ThemeExtensionTest.theme(session.pages().getFirst()));
  }
}

@UiTest
@ProbeTarget
final class ThemeOnNewPage {
  @Test
  @Theme(Theme.Mode.DARK)
  void observe(TestReporter reporter, Page page) {
    Page fresh = page.context().newPage();
    new LandingPage(fresh).open();
    reporter.publishEntry("main", ThemeExtensionTest.theme(fresh));
  }
}

@UiTest
@ProbeTarget
final class ThemeWithSessionOnly {
  @Test
  @Theme(Theme.Mode.DARK)
  void observe(TestReporter reporter, BrowserContext main, @Session GuestSession guest) {
    guest.landingPage().open();
    reporter.publishEntry("pages", String.valueOf(main.pages().size()));
  }
}
