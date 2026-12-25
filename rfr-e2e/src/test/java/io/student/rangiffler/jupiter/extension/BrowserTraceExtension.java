package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class BrowserTraceExtension implements BeforeEachCallback, AfterTestExecutionCallback {
  @Override
  public void beforeEach(ExtensionContext context) {
    BrowserContextExtension.getOrCreateBrowserContext(context).tracing()
        .start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
  }

  @Override
  public void afterTestExecution(ExtensionContext context) throws IOException {
    Tracing tracing = BrowserContextExtension.getOrCreateBrowserContext(context).tracing();
    if (context.getExecutionException().isEmpty()) {
      tracing.stop();
      return;
    }

    Path file = Files.createTempFile("playwright-trace-", ".zip");
    try {
      tracing.stop(new Tracing.StopOptions().setPath(file));
      try (var stream = Files.newInputStream(file)) {
        Allure.attachment("Playwright trace", "application/zip", stream, AttachmentOptions.withFileExtension("zip"));
      }
    } finally {
      Files.deleteIfExists(file);
    }
  }
}
