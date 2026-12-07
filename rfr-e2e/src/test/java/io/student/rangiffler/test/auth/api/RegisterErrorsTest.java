package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import io.student.rangiffler.jupiter.annotation.User;
import java.net.CookieManager;
import java.net.CookiePolicy;
import okhttp3.CookieJar;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ApiTest
@DisplayName("API rfr-auth: ошибки регистрации")
class RegisterErrorsTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @ParameterizedTest(name = "{3}")
  @CsvSource(value = {
      "'rfr a1b2', pw3k9, pw3k9, Username must not contain whitespaces",
      "rf, pw7q1, pw7q1, Allowed username length should be from 3 to 50 characters",
      "rfr_c4e8, p1, p1, Allowed password length should be from 3 to 12 characters",
      "rfr_d9f3, 'pw 5m2', 'pw 5m2', Password must not contain whitespaces",
      "rfr_b7a0, pw5m2, pw5m3, Passwords should be equal"
  })
  @DisplayName("Форма с неверным полем отклоняется с 400 и сообщением валидации")
  void rejectsInvalidForm(String username, String password, String passwordSubmit, String message) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(api.register(csrf(cookies), username, password, passwordSubmit, cookies))
        .hasStatus(400)
        .hasBodyContaining(message)
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Занятое имя пользователя отклоняется с 400 и сообщением already exists")
  void rejectsExistingUsername(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(api.register(csrf(cookies), user.username(), "pw8d4", "pw8d4", cookies))
        .hasStatus(400)
        .hasBodyContaining("Username `" + user.username() + "` already exists")
        .matchesSpec(spec);
  }

  private String csrf(CookieJar cookies) {
    return new CsrfToken(api.registerPage(cookies).body()).value();
  }
}
