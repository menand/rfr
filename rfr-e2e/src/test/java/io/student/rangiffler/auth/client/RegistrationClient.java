package io.student.rangiffler.auth.client;

import io.qameta.allure.Param;
import io.qameta.allure.Step;
import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.TaggedCookies;

import java.net.CookieManager;
import java.net.CookiePolicy;

import okhttp3.CookieJar;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;

import static io.qameta.allure.model.Parameter.Mode.MASKED;

public final class RegistrationClient {
  private final AuthApi api;

  public RegistrationClient() {
    this(new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()));
  }

  private RegistrationClient(HttpClients http) {
    this(http.api(AuthApi.class));
  }

  private RegistrationClient(AuthApi api) {
    this.api = api;
  }

  @Step("Зарегистрировать пользователя через API: {username} / {password}")
  public void register(String username, @Param(mode = MASKED) String password) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    api.register(
        new CsrfToken(
            api.registerPage(cookies).body()
        ).value(),
        username,
        password,
        password,
        cookies
    ).body();
  }
}
