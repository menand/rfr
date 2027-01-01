package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import java.util.ArrayList;
import java.util.List;

public final class GqlStubs implements AutoCloseable {
  private final BrowserContext context;
  private final List<GqlOperation> operations;

  public GqlStubs(BrowserContext context) {
    this(context, new ArrayList<>());
  }

  GqlStubs(BrowserContext context, List<GqlOperation> operations) {
    this.context = context;
    this.operations = operations;
  }

  public GqlStubs add(GqlOperation operation) {
    operations.add(operation);
    context.route(graphql(), operation);
    return this;
  }

  @Step("Удерживать GraphQL-операцию {operation}")
  public HeldOperation hold(String operation) {
    HeldOperation held = new HeldOperation(operation);
    add(held);
    return held;
  }

  @Step("Ответить на GraphQL-операцию {operation} телом из {resource}")
  public GqlStubs shouldReturnBody(String operation, String resource) {
    return add(new StubbedOperation(operation, resource));
  }

  @Step("Подменить в ответе GraphQL-операции {operation} значение {path} на {value}")
  public GqlStubs shouldPatchBody(String operation, String path, Object value) {
    return add(new PatchedOperation(operation, path, value));
  }

  @Step("Ответить на GraphQL-операцию {operation} ошибкой {type}: {text}")
  public GqlStubs error(String operation, GqlErrorType type, String text) {
    return add(new StubbedOperation(operation, () -> type.response(text)));
  }

  @Override
  public void close() {
    RuntimeException first = null;
    for (GqlOperation operation : operations) {
      try {
        context.unroute(graphql(), operation);
      } catch (RuntimeException failure) {
        if (first == null) {
          first = failure;
        } else if (first != failure) {
          first.addSuppressed(failure);
        }
      }
    }
    operations.clear();
    if (first != null) {
      throw first;
    }
  }

  private static String graphql() {
    return TestConfig.apiUrl() + "/graphql";
  }
}
