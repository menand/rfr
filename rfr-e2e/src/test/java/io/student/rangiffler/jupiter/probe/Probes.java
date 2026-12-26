package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

final class Probes {
  private Probes() {
  }

  static EngineExecutionResults run(Class<?> target) {
    return EngineTestKit.engine("junit-jupiter")
        .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
        .selectors(selectClass(target))
        .execute();
  }

  static EngineExecutionResults runInOwnThread(Class<?> target) {
    ExecutorService thread = Executors.newSingleThreadExecutor();
    try {
      return thread.submit(() -> run(target)).get(3, TimeUnit.MINUTES);
    } catch (InterruptedException interruption) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while probe target " + target.getSimpleName() + " ran", interruption);
    } catch (ExecutionException | TimeoutException failure) {
      throw new IllegalStateException("Probe target " + target.getSimpleName() + " did not finish in its own thread", failure);
    } finally {
      thread.shutdownNow();
    }
  }

  static Throwable failure(Class<?> target) {
    return failure(run(target));
  }

  static Throwable failure(EngineExecutionResults results) {
    return results.testEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class))
        .flatMap(result -> result.getThrowable().stream())
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Probe target did not fail"));
  }

  static String requiredEntry(Map<String, String> entries, String key) {
    String value = entries.get(key);
    assertNotNull(value, "Missing probe entry: " + key);
    assertFalse(value.isBlank(), "Blank probe entry: " + key);
    return value;
  }

  static Map<String, String> entries(EngineExecutionResults results) {
    Map<String, String> entries = new HashMap<>();
    results.allEvents().reportingEntryPublished().stream()
        .map(event -> event.getRequiredPayload(ReportEntry.class))
        .forEach(entry -> entries.putAll(entry.getKeyValuePairs()));
    assertFalse(entries.isEmpty(), "Probe did not publish any entries");
    return entries;
  }
}
