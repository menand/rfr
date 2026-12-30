package io.student.rangiffler.session.fixture;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.student.rangiffler.report.AllureFixtures;

public final class AllureSessionFixture<T> implements SessionFixture<T> {
  private final SessionFixture<T> origin;
  private final String name;
  private final AllureFixtures fixtures;

  public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope) {
    this(origin, name, scope, Allure.getLifecycle());
  }

  public AllureSessionFixture(SessionFixture<T> origin, String name, AllureExternalKey scope, AllureLifecycle lifecycle) {
    this.origin = origin;
    this.name = name;
    this.fixtures = new AllureFixtures(scope, lifecycle);
  }

  @Override
  public T session() {
    return origin.session();
  }

  @Override
  public void create() {
    fixtures.before("Открыть сессию " + name, origin::create);
  }

  @Override
  public void close() {
    fixtures.after("Закрыть сессию " + name, origin::close);
  }
}
