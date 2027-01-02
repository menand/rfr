package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.MainPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Главная страница с SQL-предусловием")
class MainPageTest {
  @Test
  @DisplayName("После входа в основном окне второе окно остаётся гостевым")
  void loginKeepsOtherContextGuest(Page page, @ApiLogin @User TestUser user, @Session GuestSession guest) {
    new MainPage(page).open()
        .checkThatMainElementsVisible();

    guest.landingPage().open().checkThatLoginAvailable();
  }

  @Test
  @DisplayName("Подготовленный пользователь входит через UI и видит главную")
  void preparedUserCanLogin(Page page, @User TestUser user) {
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatMainElementsVisible()
        .clickProfile()
        .checkThatUsername(user.username());
  }
}
