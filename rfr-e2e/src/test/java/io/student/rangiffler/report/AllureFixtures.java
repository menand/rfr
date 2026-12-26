package io.student.rangiffler.report;

import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.model.FixtureResult;
import io.qameta.allure.model.Status;
import io.qameta.allure.util.ResultsUtils;
import java.util.function.BiConsumer;

public record AllureFixtures(AllureExternalKey scope, AllureLifecycle lifecycle) {
  public void before(String name, Runnable action) {
    run((key, result) -> lifecycle.startBeforeFixture(scope, key, result), name, action);
  }

  public void after(String name, Runnable action) {
    run((key, result) -> lifecycle.startAfterFixture(scope, key, result), name, action);
  }

  private void run(BiConsumer<AllureExternalKey, FixtureResult> start, String name, Runnable action) {
    AllureExternalKey key = AllureExternalKey.random(AllureFixtures.class);
    start.accept(key, new FixtureResult().setName(name));
    try {
      action.run();
      lifecycle.updateFixture(key, fixture -> fixture.setStatus(Status.PASSED));
    } catch (RuntimeException | Error failure) {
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
