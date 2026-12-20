package io.student.rangiffler.jupiter.probe;

import com.sun.net.httpserver.HttpServer;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.StandReadinessExtension;
import io.student.rangiffler.stand.HttpService;
import io.student.rangiffler.stand.Service;
import io.student.rangiffler.stand.Stand;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

@Tag("engine-probe")
class StandReadinessExtensionTest {
  private final AtomicInteger requests = new AtomicInteger();
  private HttpServer server;

  @AfterEach
  void stopServer() {
    if (server != null) {
      server.stop(0);
    }
  }

  @Test
  void testsRunWhenServiceRespondsLater() throws IOException {
    AtomicLong firstRequest = new AtomicLong();
    var results = run(Guarded.class, true, Duration.ofSeconds(10), () -> {
      long now = System.nanoTime();
      firstRequest.compareAndSet(0, now);
      return now - firstRequest.get() >= Duration.ofSeconds(2).toNanos();
    });
    assertEquals(1, results.testEvents().succeeded().count());
    assertTrue(requests.get() > 1);
  }

  @Test
  void testsDontRunWhenServiceStaysSilent() throws IOException {
    var results = run(Guarded.class, true, Duration.ofMillis(700), () -> false);
    assertTrue(requests.get() > 0);
    assertEquals(0, results.testEvents().started().count());
    assertEquals(1, results.containerEvents().failed().count());
  }

  @Test
  void failureNamesSilentService() throws IOException {
    var results = run(Guarded.class, true, Duration.ofMillis(700), () -> false);
    assertTrue(results.containerEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class))
        .flatMap(result -> result.getThrowable().stream())
        .anyMatch(error -> error instanceof IllegalStateException
            && error.getMessage().contains("rfr-stub-7319") && error.getMessage().contains("start the stub")));
  }

  @Test
  void disabledCheckSendsNoRequests() throws IOException {
    var results = run(Guarded.class, false, Duration.ofMillis(700), () -> false);
    assertEquals(1, results.testEvents().succeeded().count());
    assertEquals(0, requests.get());
  }

  @Test
  void untaggedClassSendsNoRequests() throws IOException {
    var results = run(Untagged.class, true, Duration.ofMillis(700), () -> false);
    assertEquals(1, results.testEvents().succeeded().count());
    assertEquals(0, requests.get());
  }

  @Test
  void deadlineStopsPollingBeforeNextService() throws InterruptedException {
    record Stub(String name, String hint, BooleanSupplier response) implements Service {
      @Override
      public boolean responds() {
        return response.getAsBoolean();
      }
    }

    CountDownLatch interrupted = new CountDownLatch(1);
    Service slow = new Stub("slow", "start slow", () -> {
      try {
        Thread.sleep(Duration.ofSeconds(2));
      } catch (InterruptedException cancelled) {
        interrupted.countDown();
        Thread.currentThread().interrupt();
      }
      return true;
    });
    Service next = new Stub("next", "start next", () -> {
      requests.incrementAndGet();
      return true;
    });
    Stand stand = new Stand(List.of(slow, next), Duration.ofMillis(700), Duration.ofMillis(100));
    var failure = assertThrows(IllegalStateException.class, stand::await);
    assertTrue(interrupted.await(1, TimeUnit.SECONDS), "The slow request was not cancelled");
    assertTrue(failure.getMessage().contains("slow"));
    assertEquals(0, requests.get(), "A service was polled after the deadline");
  }

  private EngineExecutionResults run(Class<?> target, boolean check, Duration timeout, BooleanSupplier ready)
      throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/", exchange -> {
      try (exchange) {
        requests.incrementAndGet();
        exchange.sendResponseHeaders(ready.getAsBoolean() ? 200 : 503, -1);
      }
    });
    server.start();
    return EngineTestKit.engine("junit-jupiter")
        .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
        .configurationParameter(ProbeTargetCondition.PARAMETER, "true")
        .configurationParameter("stub.port", Integer.toString(server.getAddress().getPort()))
        .configurationParameter("stub.check", Boolean.toString(check))
        .configurationParameter("stub.timeout", timeout.toString())
        .selectors(selectClass(target))
        .execute();
  }

  static final class StubbedStand implements BeforeAllCallback {
    @Override
    public void beforeAll(ExtensionContext context) throws Exception {
      String port = context.getConfigurationParameter("stub.port").orElseThrow();
      boolean check = context.getConfigurationParameter("stub.check", Boolean::parseBoolean).orElseThrow();
      Duration timeout = context.getConfigurationParameter("stub.timeout", Duration::parse).orElseThrow();
      URI uri = URI.create("http://localhost:" + port);
      HttpService stub = new HttpService("rfr-stub-7319", "start the stub", uri);
      Stand stand = new Stand(List.of(stub), timeout, Duration.ofMillis(100));
      new StandReadinessExtension(check, "probe-stand", stand).beforeAll(context);
    }
  }

  @ProbeTarget
  @Tag("probe-stand")
  @ExtendWith(StubbedStand.class)
  static final class Guarded {
    @Test
    void observe() {
    }
  }

  @ProbeTarget
  @ExtendWith(StubbedStand.class)
  static final class Untagged {
    @Test
    void observe() {
    }
  }
}
