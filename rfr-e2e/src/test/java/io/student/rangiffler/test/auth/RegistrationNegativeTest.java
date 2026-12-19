package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.SingleUserFixture;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("ui")
@UsePlaywright
@DisplayName("Негативная регистрация")
class RegistrationNegativeTest {
  @Test
  @DisplayName("Регистрация с несовпадающими паролями отклоняется")
  void mismatchedPasswordsAreRejected(Page page) {
    TestUser user = TestUser.unique();

    try (SingleUserFixture fixture = new SingleUserFixture(user)) {
      new LandingPage(page).open()
          .clickRegister()
          .fillRegistrationForm(user.username(), user.password(), "Different1")
          .clickSignUpRejected()
          .checkThatError("Passwords should be equal");
    }
  }

  @Test
  @DisplayName("Регистрация с занятым именем пользователя отклоняется")
  void existingUsernameIsRejected(Page page, @User TestUser user) {
    new LandingPage(page).open()
        .clickRegister()
        .fillRegistrationForm(user.username(), user.password(), user.password())
        .clickSignUpRejected()
        .checkThatError("Username `%s` already exists".formatted(user.username()));
  }
}
