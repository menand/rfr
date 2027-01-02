package io.student.rangiffler.auth.client;

import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.auth.Pkce;
import io.student.rangiffler.auth.Tokens;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.http.HttpClients;

import java.net.CookieManager;
import java.net.CookiePolicy;

import io.student.rangiffler.http.TaggedCookies;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;

import static io.qameta.allure.model.Parameter.Mode.MASKED;

public final class OAuthClient {
  private static final String CLIENT_ID = "client";

  private final AuthApi api;

  public OAuthClient() {
    this(new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()));
  }

  private OAuthClient(HttpClients http) {
    this(http.api(AuthApi.class));
  }

  private OAuthClient(AuthApi api) {
    this.api = api;
  }

  @Step("Войти через OAuth без браузера: {username} / {password}")
  public Tokens login(String username, @Param(mode = MASKED) String password) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    Pkce pkce = new Pkce();
    HttpUrl loginPage = api.authorize(
        "code",
        CLIENT_ID,
        "openid",
        redirectUri(),
        pkce.challenge(),
        "S256",
        null,
        cookies
    ).redirect();

    HttpUrl authorization = api.login(
        new CsrfToken(
            api.page(
                loginPage.toString(),
                cookies
            ).body()
        ).value(),
        username,
        password,
        cookies
    ).redirect();

    if (authorization.encodedPath().equals("/login")) {
      throw new IllegalStateException("Authorization server rejected credentials of user " + username);
    }

    String code = api.page(
        authorization.toString(),
        cookies
    ).redirect().queryParameter("code");

    if (code == null) {
      throw new IllegalStateException("Authorization server returned no code for user " + username);
    }

    return new Tokens(
        api.token(
            code,
            redirectUri(),
            pkce.verifier(),
            "authorization_code",
            CLIENT_ID
        ).body()
    );
  }

  private static String redirectUri() {
    return TestConfig.frontUrl() + "/authorized";
  }
}
