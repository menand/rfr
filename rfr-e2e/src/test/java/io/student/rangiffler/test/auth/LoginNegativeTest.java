package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.Options;
import com.microsoft.playwright.junit.OptionsFactory;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("ui")
@UsePlaywright(LoginNegativeTest.EnglishLocale.class)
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

  public static class EnglishLocale implements OptionsFactory {
    @Override
    public Options getOptions() {
      return new Options().setContextOptions(new Browser.NewContextOptions().setLocale("en-US"));
    }
  }
}
