package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.ApiProfile;
import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.UserExtension;
import java.lang.reflect.Parameter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;

import static io.student.rangiffler.jupiter.probe.Probes.entries;
import static io.student.rangiffler.jupiter.probe.Probes.failure;
import static io.student.rangiffler.jupiter.probe.Probes.requiredEntry;
import static io.student.rangiffler.jupiter.probe.Probes.run;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("db")
class ApiLoginExtensionTest {
  @Test
  void requiresUserAnnotation() {
    checkFailure(MissingUser.class, "Parameter 0 of test missingUser needs @ApiLogin @User TestUser", 1);
  }

  @Test
  void requiresTestUserType() {
    checkFailure(WrongType.class, "Parameter 0 of test wrongType needs @ApiLogin @User TestUser", 0);
  }

  @Test
  void rejectsTwoLogins() {
    checkFailure(TwoLogins.class,
        "Test twoLogins has 2 @ApiLogin parameters while the main browser context signs in one user", 0, 1);
  }

  private void checkFailure(Class<?> target, String message, int... indexes) {
    var results = run(target);
    assertEquals(1, results.testEvents().failed().count());
    assertEquals(message, assertInstanceOf(ExtensionConfigurationException.class, failure(results)).getMessage());
    var report = entries(results);
    for (int index : indexes) {
      String username = requiredEntry(report, "username-" + index);
      assertFalse(new AuthAccount(username, "").exists());
      assertFalse(new ApiProfile(username).exists());
    }
  }

  static final class ObserveUsers implements BeforeTestExecutionCallback {
    @Override
    public void beforeTestExecution(ExtensionContext context) {
      Parameter[] parameters = context.getRequiredTestMethod().getParameters();
      for (int index = 0; index < parameters.length; index++) {
        if (parameters[index].isAnnotationPresent(User.class)) {
          TestUser user = UserExtension.user(context, index);
          assertTrue(new AuthAccount(user.username(), user.password()).exists());
          assertTrue(new ApiProfile(user.username()).exists());
          context.publishReportEntry("username-" + index, user.username());
        }
      }
    }
  }

  @ProbeTarget
  @ExtendWith(ObserveUsers.class)
  static class MissingUser {
    @Test
    void missingUser(@ApiLogin TestUser invalid, @User TestUser control) {
    }
  }

  @ProbeTarget
  @ExtendWith(ObserveUsers.class)
  static class WrongType {
    @Test
    void wrongType(@ApiLogin @User String invalid) {
    }
  }

  @ProbeTarget
  @ExtendWith(ObserveUsers.class)
  static class TwoLogins {
    @Test
    void twoLogins(@ApiLogin @User TestUser first, @ApiLogin @User TestUser second) {
    }
  }
}
