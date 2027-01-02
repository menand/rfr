package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.auth.client.OAuthClient;
import io.student.rangiffler.auth.client.RegistrationClient;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.fixture.SingleUserFixture;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;

import java.net.CookieManager;
import java.net.CookiePolicy;

import okhttp3.CookieJar;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: регистрация")
class RegistrationApiTest {
  private final AuthApi api = new HttpClients(
      TestConfig.authUrl() + "/",
      false,
      new TaggedCookies()
  ).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Страница регистрации отдаёт форму с _csrf")
  void showsRegistrationForm() {
    assertThat(api.registerPage(new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))))
        .hasStatus(200)
        .hasBodyContaining("name=\"_csrf\"")
        .hasHeaderContaining("Content-Type", "text/html");
  }

  @Test
  @DisplayName("Регистрация с верной формой отвечает 201 и страницей Congratulations")
  void registersNewUser() {
    TestUser user = TestUser.unique();
    try (var registration = SingleUserFixture.forRegistration(user)) {
      CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
      assertThat(
          api.register(
              new CsrfToken(api.registerPage(cookies).body()).value(),
              user.username(),
              user.password(),
              user.password(),
              cookies
          )
      )
          .hasStatus(201)
          .hasBodyContaining("Congratulations")
          .hasHeaderContaining("Content-Type", "text/html");
    }
  }

  @Test
  @DisplayName("Пользователь, зарегистрированный через API, входит через OAuth и получает токен на своё имя")
  void registeredUserLogsIn() {
    TestUser user = TestUser.unique();
    try (var registration = SingleUserFixture.forRegistration(user)) {
      new RegistrationClient().register(user.username(), user.password());
      assertThat(api.userinfo("Bearer " + new OAuthClient().login(user.username(), user.password()).accessToken()))
          .hasStatus(200)
          .hasJsonPath("$.sub", user.username())
          .matchesSpec(spec);
    }
  }
}
