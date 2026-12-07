package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.auth.Pkce;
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

@ApiTest
@DisplayName("API rfr-auth: ошибки входа")
class LoginErrorsTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Неверный пароль возвращает на страницу входа с параметром error")
  void rejectsWrongPassword(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(api.login(csrf(cookies), user.username(), "rfr-wrong-6b2d", cookies))
        .redirectsTo(TestConfig.authUrl() + "/login?error")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Неизвестный пользователь возвращается на страницу входа с параметром error")
  void rejectsUnknownUser() {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(api.login(csrf(cookies), "rfr_unknown_8e4c", "rfr-any-7d10", cookies))
        .redirectsTo(TestConfig.authUrl() + "/login?error")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Страница входа после неудачной попытки сообщает Bad credentials")
  void reportsBadCredentials(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    api.login(csrf(cookies), user.username(), "rfr-wrong-2a95", cookies).redirect();
    assertThat(api.page(TestConfig.authUrl() + "/login?error", cookies))
        .hasStatus(200)
        .hasBodyContaining("Bad credentials")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Страница входа без сохранённого OAuth-запроса уводит на фронтенд")
  void redirectsLoginPageWithoutOAuthRequestToFront() {
    assertThat(api.loginPage(new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))))
        .redirectsTo(TestConfig.frontUrl())
        .matchesSpec(spec);
  }

  private String csrf(CookieJar cookies) {
    return new CsrfToken(
        api.page(
            api.authorize("code", "client", "openid", TestConfig.frontUrl() + "/authorized", new Pkce().challenge(), "S256", null, cookies)
                .redirect()
                .toString(),
            cookies
        ).body()
    ).value();
  }
}
