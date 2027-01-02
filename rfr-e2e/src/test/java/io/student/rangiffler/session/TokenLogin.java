package io.student.rangiffler.session;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;
import io.student.rangiffler.auth.Tokens;
import io.student.rangiffler.auth.client.OAuthClient;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.ui.page.LandingPage;
import java.util.List;

public final class TokenLogin {
  private final TestUser user;

  public TokenLogin(TestUser user) {
    this.user = user;
  }

  @Step("Войти через API пользователем {this.user} и положить его токены в localStorage фронта")
  public void signIn(Page page) {
    new LandingPage(page).open();
    Tokens tokens = new OAuthClient().login(user.username(), user.password());
    page.evaluate(
        "([access, id]) => { localStorage.setItem('access_token', access); localStorage.setItem('id_token', id); }",
        List.of(tokens.accessToken(), tokens.idToken())
    );
  }
}
