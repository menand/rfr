package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Негативный вход")
class LoginNegativeTest {
  @Test
  @DisplayName("Вход с неверным паролем отклоняется")
  void wrongPasswordIsRejected(Page page, @User TestUser user) {
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), "wrong-" + user.password())
        .clickSignInRejected()
        .checkThatError("Bad credentials");
  }

  @Test
  @DisplayName("Вход несуществующего пользователя отклоняется")
  void unknownUserIsRejected(Page page) {
    TestUser unknownUser = TestUser.unique();

    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(unknownUser.username(), unknownUser.password())
        .clickSignInRejected()
        .checkThatError("Bad credentials");
  }
}
