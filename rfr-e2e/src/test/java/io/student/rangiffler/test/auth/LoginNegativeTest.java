package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Негативный вход")
class LoginNegativeTest {
  @Test
  @DisplayName("Существующий пользователь с неверным паролем не входит")
  void wrongPasswordIsRejected(Page page, @User TestUser user) {
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), "Wrong" + UUID.randomUUID().toString().substring(0, 6))
        .clickSignInRejected()
        .checkThatError("Wrong credentials");
  }

  @Test
  @DisplayName("Несуществующий пользователь не входит")
  void unknownUserIsRejected(Page page) {
    TestUser stranger = TestUser.unique();
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(stranger.username(), stranger.password())
        .clickSignInRejected()
        .checkThatError("Wrong credentials");
  }
}
