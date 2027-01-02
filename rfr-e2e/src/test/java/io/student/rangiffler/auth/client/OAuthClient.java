package io.student.rangiffler.auth.client;

import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.student.rangiffler.auth.Tokens;
import io.student.rangiffler.config.TestConfig;

import java.net.CookieManager;
import java.net.CookiePolicy;

import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import retrofit2.Retrofit;

import static io.qameta.allure.model.Parameter.Mode.MASKED;

public final class OAuthClient {
  private static final String CLIENT_ID = "client";

  private final AuthApi api;

  public OAuthClient() {
    this(new OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .addNetworkInterceptor(new TaggedCookies())
        .build());
  }

  public OAuthClient(OkHttpClient http) {
    this(new Retrofit.Builder()
        .baseUrl(TestConfig.authUrl() + "/")
        .client(http)
        .build()
        .create(AuthApi.class));
  }

  private OAuthClient(AuthApi api) {
    this.api = api;
  }

  @Step("Войти через OAuth без браузера: {username} / {password}")
  public Tokens login(String username, @Param(mode = MASKED) String password) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    Pkce pkce = new Pkce();
    HttpUrl loginPage = new Reply(
        api.authorize(
            CLIENT_ID,
            redirectUri(),
            pkce.challenge(),
            cookies
        )
    ).redirect();

    HttpUrl authorization = new Reply(
        api.login(
            new CsrfToken(
                new Reply(
                    api.page(
                        loginPage.toString(),
                        cookies
                    )
                ).body()
            ).value(),
            username,
            password,
            cookies
        )).redirect();

    if (authorization.encodedPath().equals("/login")) {
      throw new IllegalStateException("Authorization server rejected credentials of user " + username);
    }

    String code = new Reply(
        api.page(
            authorization.toString(),
            cookies
        )
    ).redirect().queryParameter("code");

    if (code == null) {
      throw new IllegalStateException("Authorization server returned no code for user " + username);
    }

    return new Tokens(
        new Reply(
            api.token(
                code,
                redirectUri(),
                pkce.verifier(),
                "authorization_code",
                CLIENT_ID)
        ).body()
    );
  }

  private static String redirectUri() {
    return TestConfig.frontUrl() + "/authorized";
  }
}
