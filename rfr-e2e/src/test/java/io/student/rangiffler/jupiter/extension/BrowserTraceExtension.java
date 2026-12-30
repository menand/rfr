package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.TestAbortedException;

public final class BrowserTraceExtension implements BeforeEachCallback, AfterTestExecutionCallback, AfterEachCallback {
  private static final ExtensionContext.Namespace NAMESPACE =
      ExtensionContext.Namespace.create(BrowserTraceExtension.class);

  @Override
  public void beforeEach(ExtensionContext context) {
    if (context.getTags().contains("probe-target")) {
      return;
    }
    Tracing tracing = BrowserContextExtension.getOrCreateBrowserContext(context).tracing();
    start(tracing);
    context.getStore(NAMESPACE).put(Tracing.class, tracing);
  }

  @Override
  public void afterTestExecution(ExtensionContext context) throws IOException {
    if (context.getExecutionException().isPresent()) {
      stopMain(context);
    }
  }

  @Override
  public void afterEach(ExtensionContext context) throws IOException {
    stopMain(context);
  }

  private static void stopMain(ExtensionContext context) throws IOException {
    Tracing tracing = context.getStore(NAMESPACE).remove(Tracing.class, Tracing.class);
    if (tracing != null) {
      stop(tracing, "Playwright trace", context);
    }
  }

  static void start(Tracing tracing) {
    tracing.start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(true));
  }

  static void stop(Tracing tracing, String attachment, ExtensionContext context) throws IOException {
    Throwable failure = context.getExecutionException().orElse(null);
    if (failure == null || failure instanceof TestAbortedException) {
      tracing.stop();
      return;
    }

    Path file = Files.createTempFile("playwright-trace-", ".zip");
    try {
      tracing.stop(new Tracing.StopOptions().setPath(file));
      try (var stream = Files.newInputStream(file)) {
        Allure.attachment(attachment, "application/zip", stream, AttachmentOptions.withFileExtension("zip"));
      }
    } finally {
      Files.deleteIfExists(file);
    }
  }
}
