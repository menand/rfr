package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.ui.page.LandingPage;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.DARK;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.LIGHT;
import static io.student.rangiffler.jupiter.probe.Probes.entries;
import static io.student.rangiffler.jupiter.probe.Probes.runInOwnThread;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("engine-probe")
@Tag("ui")
@DisplayName("ThemeExtension")
class ThemeExtensionTest {
  private static final Map<String, String> DARK_PAGE = Map.of("theme", "dark", "background", "rgb(15, 21, 19)");
  private static final Map<String, String> LIGHT_PAGE = Map.of("theme", "light", "background", "rgb(244, 246, 245)");

  @Test
  void darkThemeOnMethodRendersDarkPage() {
    assertEquals(DARK_PAGE, render(MethodTheme.class));
  }

  @Test
  void methodThemeOverridesClassTheme() {
    assertEquals(LIGHT_PAGE, render(OverriddenTheme.class));
  }

  @Test
  void pageWithoutThemeIsLight() {
    assertEquals(LIGHT_PAGE, render(DefaultTheme.class));
  }

  @Test
  void outerClassThemeReachesNestedClass() {
    assertEquals(DARK_PAGE, render(OuterTheme.class));
  }

  @Test
  void themeReachesSessionContext() {
    assertEquals(DARK_PAGE, render(SessionTheme.class));
  }

  private Map<String, String> render(Class<?> target) {
    var results = runInOwnThread(target);
    results.testEvents().assertStatistics(stats -> stats.succeeded(1));
    return entries(results);
  }

  static void open(Page page, TestReporter reporter) {
    new LandingPage(page).open().checkThatLoginAvailable();
    report(page, reporter);
  }

  static void report(Page page, TestReporter reporter) {
    reporter.publishEntry(Map.of(
        "theme", page.locator("html").getAttribute("class"),
        "background", (String) page.evaluate("getComputedStyle(document.body).backgroundColor")));
  }
}

@UiTest
@ProbeTarget
final class MethodTheme {
  @Test
  @Theme(DARK)
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.open(page, reporter);
  }
}

@UiTest
@ProbeTarget
@Theme(DARK)
final class OverriddenTheme {
  @Test
  @Theme(LIGHT)
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.open(page, reporter);
  }
}

@UiTest
@ProbeTarget
final class DefaultTheme {
  @Test
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.open(page, reporter);
  }
}

@UiTest
@ProbeTarget
@Theme(DARK)
final class OuterTheme {
  @Nested
  class Inner {
    @Test
    void observe(Page page, TestReporter reporter) {
      ThemeExtensionTest.open(page, reporter);
    }
  }
}

@UiTest
@ProbeTarget
final class SessionTheme {
  @Test
  @Theme(DARK)
  void observe(BrowserContext main, @Session GuestSession guest, TestReporter reporter) {
    guest.landingPage().checkThatLoginAvailable();
    Page page = main.browser().contexts().stream()
        .filter(context -> context != main)
        .flatMap(context -> context.pages().stream())
        .findFirst().orElseThrow();
    ThemeExtensionTest.report(page, reporter);
  }
}
