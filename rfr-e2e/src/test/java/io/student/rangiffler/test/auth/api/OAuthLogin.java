package io.student.rangiffler.test.auth.api;

import io.qameta.allure.Step;
import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.auth.Pkce;
import io.student.rangiffler.auth.Tokens;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.http.ApiResponse;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;

final class OAuthLogin {
  private OAuthLogin() {
  }

  @Step("Начать авторизацию с state {state} и войти пользователем {user}")
  static ApiResponse login(AuthApi api, TestUser user, Pkce pkce, String state, CookieJar cookies) {
    return api.login(
        new CsrfToken(
            api.page(
                api.authorize(
                    "code",
                    "client",
                    "openid",
                    TestConfig.frontUrl() + "/authorized",
                    pkce.challenge(),
                    "S256",
                    state,
                    cookies
                ).redirect().toString(),
                cookies
            ).body()
        ).value(),
        user.username(),
        user.password(),
        cookies
    );
  }

  @Step("Пройти авторизацию с state {state} пользователем {user} до redirect_uri клиента")
  static HttpUrl authorized(AuthApi api, TestUser user, Pkce pkce, String state, CookieJar cookies) {
    return api.page(login(api, user, pkce, state, cookies).redirect().toString(), cookies).redirect();
  }

  @Step("Получить токены пользователя {user} через authorization code с PKCE")
  static Tokens tokens(AuthApi api, TestUser user, CookieJar cookies) {
    Pkce pkce = new Pkce();
    return new Tokens(
        api.token(
            authorized(api, user, pkce, "st-tokens", cookies).queryParameter("code"),
            TestConfig.frontUrl() + "/authorized",
            pkce.verifier(),
            "authorization_code",
            "client"
        ).body()
    );
  }
}
