package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import java.lang.reflect.Proxy;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SessionSetupTest {
  @Test
  @DisplayName("При сбое настройки контекст сразу закрывается с сохранением обеих ошибок")
  void closesContextOnSetupFailure() {
    var setup = new IllegalStateException("timeout");
    var close = new IllegalStateException("close");
    BrowserContext browser = (BrowserContext) Proxy.newProxyInstance(
        BrowserContext.class.getClassLoader(), new Class<?>[]{BrowserContext.class},
        (proxy, method, args) -> {
          switch (method.getName()) {
            case "setDefaultTimeout" -> throw setup;
            case "pages" -> { return List.of(); }
            case "close" -> throw close;
            default -> throw new AssertionError(method);
          }
        });

    var failure = assertThrows(IllegalStateException.class,
        () -> SessionExtension.registerSession(browser, null, 0, null, false));

    assertSame(setup, failure);
    assertArrayEquals(new Throwable[]{close}, failure.getSuppressed());
  }
}
