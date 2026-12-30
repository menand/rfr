package io.student.rangiffler.test.network;

import com.microsoft.playwright.BrowserContext;
import io.student.rangiffler.network.GqlOperation;
import io.student.rangiffler.network.GqlStubs;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GqlStubsCleanupTest {
  @Test
  @DisplayName("При ошибках unroute снимаются остальные стабы и сохраняется первая ошибка")
  void closeAttemptsEveryHandlerAndPreservesFailures() {
    var first = new IllegalStateException("GetFriends");
    var second = new IllegalStateException("GetPeople");
    List<GqlOperation> attempted = new ArrayList<>();
    BrowserContext context = (BrowserContext) Proxy.newProxyInstance(
        BrowserContext.class.getClassLoader(), new Class<?>[]{BrowserContext.class},
        (proxy, method, args) -> {
          if (method.getName().equals("unroute")) {
            attempted.add((GqlOperation) args[1]);
            if (attempted.size() == 1) {
              throw first;
            }
            if (attempted.size() == 2) {
              throw second;
            }
          }
          return null;
        });
    GqlStubs stubs = new GqlStubs(context);
    var handlers = List.of(stubs.hold("GetFriends"), stubs.hold("GetPeople"), stubs.hold("GetFeed"));

    var failure = assertThrows(IllegalStateException.class, stubs::close);

    assertEquals(handlers, attempted);
    assertSame(first, failure);
    assertArrayEquals(new Throwable[]{second}, failure.getSuppressed());

    stubs.close();
    assertEquals(handlers, attempted);
  }
}
