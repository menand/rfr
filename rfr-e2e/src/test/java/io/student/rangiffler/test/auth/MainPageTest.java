package io.student.rangiffler.test.auth;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.jupiter.extension.UserExtension;
import io.student.rangiffler.ui.page.LandingPage;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;

@UiTest
@DisplayName("Главная страница с SQL-предусловием")
class MainPageTest {
  @Test
  @DisplayName("Подготовленный пользователь входит через UI и видит главную")
  void preparedUserCanLogin(Page page, @User TestUser user) {
    page.navigate("http://127.0.0.1:1");
    new LandingPage(page).open()
        .clickLogin()
        .fillLoginForm(user.username(), user.password())
        .clickSignIn()
        .checkThatMainElementsVisible()
        .clickProfile()
        .checkThatUsername(user.username());
  }
}
