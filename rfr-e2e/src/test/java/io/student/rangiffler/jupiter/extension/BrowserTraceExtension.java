package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class BrowserTraceExtension implements BeforeEachCallback, AfterTestExecutionCallback {
  @Override
  public void beforeEach(ExtensionContext context) {
    start(BrowserContextExtension.getOrCreateBrowserContext(context).tracing());
  }

  @Override
  public void afterTestExecution(ExtensionContext context) throws IOException {
    stop(BrowserContextExtension.getOrCreateBrowserContext(context).tracing(), "Playwright trace", context);
  }

  static void start(Tracing tracing) {
    tracing.start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
  }

  static void stop(Tracing tracing, String attachment, ExtensionContext context) throws IOException {
    if (context.getExecutionException().isEmpty()) {
      tracing.stop();
      return;
    }
    Path trace = Files.createTempFile("trace", ".zip");
    try {
      tracing.stop(new Tracing.StopOptions().setPath(trace));
      try (InputStream stream = Files.newInputStream(trace)) {
        Allure.attachment(attachment, "application/zip", stream, AttachmentOptions.withFileExtension("zip"));
      }
    } finally {
      Files.deleteIfExists(trace);
    }
  }
}
