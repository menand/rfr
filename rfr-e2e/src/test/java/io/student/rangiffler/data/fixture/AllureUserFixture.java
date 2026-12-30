package io.student.rangiffler.data.fixture;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.report.AllureFixtures;

public final class AllureUserFixture implements UserFixture {
  private final UserFixture origin;
  private final AllureFixtures fixtures;

  public AllureUserFixture(UserFixture origin, AllureExternalKey scope) {
    this(origin, scope, Allure.getLifecycle());
  }

  public AllureUserFixture(UserFixture origin, AllureExternalKey scope, AllureLifecycle lifecycle) {
    this.origin = origin;
    this.fixtures = new AllureFixtures(scope, lifecycle);
  }

  @Override
  public TestUser user() {
    return origin.user();
  }

  @Override
  public void create() {
    fixtures.before("Создать пользователя " + origin.user().username(), origin::create);
  }

  @Override
  public void close() {
    fixtures.after("Удалить пользователя " + origin.user().username(), origin::close);
  }
}
