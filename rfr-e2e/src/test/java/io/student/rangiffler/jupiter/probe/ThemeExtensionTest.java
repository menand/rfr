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
  private static final Map<String, String> DARK_PAGE = Map.of(
      "theme", "dark", "background", "rgb(15, 21, 19)", "prefersDark", "true");
  private static final Map<String, String> LIGHT_PAGE = Map.of(
      "theme", "light", "background", "rgb(244, 246, 245)", "prefersDark", "false");

  @Test
  void darkThemeOnMethodRendersDarkPage() {
    var page = render(MethodTheme.class);
    assertEquals("dark rgb(15, 21, 19)", page.remove("firstFrame"));
    assertEquals(DARK_PAGE, page);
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

  @Test
  void themeReachesNewPageOfMainContext() {
    assertEquals(DARK_PAGE, render(NewPageTheme.class));
  }

  @Test
  void sessionOnlyTestDoesNotOpenMainPage() {
    assertEquals("0", render(SessionOnlyTheme.class).get("mainPages"));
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
        "theme", (String) page.evaluate("document.documentElement.className"),
        "prefersDark", page.evaluate("matchMedia('(prefers-color-scheme: dark)').matches").toString(),
        "background", (String) page.evaluate("getComputedStyle(document.body).backgroundColor")));
  }
}

@UiTest
@ProbeTarget
final class MethodTheme {
  @Test
  @Theme(DARK)
  void observe(Page page, TestReporter reporter) {
    page.addInitScript("""
        window.firstFrame = new Promise(resolve => {
          function capture() {
            if (!document.getElementById('root')?.firstElementChild) {
              requestAnimationFrame(capture);
              return;
            }
            resolve(document.documentElement.className + ' ' + getComputedStyle(document.body).backgroundColor);
          }
          requestAnimationFrame(capture);
        });
        """);
    ThemeExtensionTest.open(page, reporter);
    reporter.publishEntry("firstFrame", (String) page.evaluate("window.firstFrame"));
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

@UiTest
@ProbeTarget
@Theme(DARK)
final class NewPageTheme {
  @Test
  void observe(Page page, TestReporter reporter) {
    ThemeExtensionTest.open(page.context().newPage(), reporter);
  }
}

@UiTest
@ProbeTarget
@Theme(DARK)
final class SessionOnlyTheme {
  @Test
  void observe(BrowserContext main, @Session GuestSession guest, TestReporter reporter) {
    guest.landingPage().checkThatLoginAvailable();
    reporter.publishEntry("mainPages", String.valueOf(main.pages().size()));
  }
}
