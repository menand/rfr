package io.student.rangiffler.session;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;
import io.student.rangiffler.auth.Tokens;
import java.util.List;

public final class BrowserTokens {
  private final Tokens tokens;

  public BrowserTokens(Tokens tokens) {
    this.tokens = tokens;
  }

  @Step("Положить access и id token в localStorage фронта")
  public void store(Page page) {
    page.evaluate(
        "([access, id]) => { localStorage.setItem('access_token', access); localStorage.setItem('id_token', id); }",
        List.of(tokens.accessToken(), tokens.idToken())
    );
  }
}
