package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.annotation.Theme;
import java.util.Optional;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

public final class ThemeExtension implements BeforeEachCallback {
  @Override
  public void beforeEach(ExtensionContext context) {
    mode(context).ifPresent(mode -> Allure.step("Включить тему " + mode + " до первой загрузки страницы", () -> {
      BrowserContext browser = BrowserContextExtension.getOrCreateBrowserContext(context);
      browser.addInitScript(mode.script());
      browser.pages().forEach(page -> emulate(page, mode));
      browser.onPage(page -> emulate(page, mode));
    }));
  }

  static Optional<Theme.Mode> mode(ExtensionContext context) {
    return AnnotationSupport.findAnnotation(context.getTestMethod(), Theme.class)
        .or(() -> AnnotationSupport.findAnnotation(context.getRequiredTestClass(), Theme.class,
            context.getEnclosingTestClasses()))
        .map(Theme::value);
  }

  private static void emulate(Page page, Theme.Mode mode) {
    page.emulateMedia(new Page.EmulateMediaOptions().setColorScheme(mode.scheme()));
  }
}
