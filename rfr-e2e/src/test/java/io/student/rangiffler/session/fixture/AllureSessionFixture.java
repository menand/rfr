package io.student.rangiffler.session.fixture;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.util.ResultsUtils;
import java.util.function.BiConsumer;

public final class AllureSessionFixture<T> implements SessionFixture<T> {
  private final SessionFixture<T> origin;
  private final String name;
  private final AllureExternalKey scope;
  private final AllureLifecycle lifecycle;

  public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope) {
    this(origin, name, scope, Allure.getLifecycle());
  }

  public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope, AllureLifecycle lifecycle) {
    this.origin = origin;
    this.name = name;
    this.scope = scope;
    this.lifecycle = lifecycle;
  }

  @Override
  public T session() {
    return origin.session();
  }

  @Override
  public void create() {
    run((key, result) -> lifecycle.startBeforeFixture(scope, key, result), "Открыть сессию " + name, origin::create);
  }

  @Override
  public void close() {
    run((key, result) -> lifecycle.startAfterFixture(scope, key, result), "Закрыть сессию " + name, origin::close);
  }

  private void run(BiConsumer<AllureExternalKey, FixtureResult> start, String title, Runnable action) {
    AllureExternalKey key = AllureExternalKey.random(AllureSessionFixture.class);
    start.accept(key, new FixtureResult().setName(title));
    try {
      action.run();
      lifecycle.updateFixture(key, fixture -> fixture.setStatus(Status.PASSED));
    } catch (RuntimeException failure) {
      lifecycle.updateFixture(key, fixture -> {
        ResultsUtils.getStatus(failure).ifPresent(fixture::setStatus);
        ResultsUtils.getStatusDetails(failure).ifPresent(fixture::setStatusDetails);
      });
      throw failure;
    } finally {
      lifecycle.stopFixture(key);
    }
  }
}
