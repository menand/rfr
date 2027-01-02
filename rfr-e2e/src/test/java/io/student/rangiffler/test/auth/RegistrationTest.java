package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.fixture.SingleUserFixture;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Регистрация через UI")
class RegistrationTest {
  @Test
  @DisplayName("Новый пользователь регистрируется, входит и видит главную")
  void registeredUserCanLogin(Page page) {
    TestUser user = TestUser.unique();
    try (var fixture = SingleUserFixture.forRegistration(user)) {
      new LandingPage(page).open()
          .clickRegister()
          .fillRegistrationForm(user.username(), user.password(), user.password())
          .clickSignUp()
          .checkThatRegistrationSucceeded()
          .clickSignIn()
          .clickLogin()
          .fillLoginForm(user.username(), user.password())
          .clickSignIn()
          .checkThatMainElementsVisible()
          .clickProfile()
          .checkThatUsername(user.username());
    }
  }
}
