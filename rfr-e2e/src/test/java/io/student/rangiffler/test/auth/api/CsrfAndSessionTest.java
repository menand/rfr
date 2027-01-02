package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.CsrfToken;
import io.student.rangiffler.auth.Pkce;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.fixture.SingleUserFixture;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.util.List;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: CSRF и сессия в цепочках фильтров")
class CsrfAndSessionTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Вход без _csrf запрещён с 403")
  void forbidsLoginWithoutCsrf() {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    loginCsrf(cookies);
    assertThat(api.login(null, "rfr_nocsrf_1e7b", "rfr-pw-4c2a", cookies))
        .hasStatus(403)
        .hasHeaderContaining("Content-Type", "text/html");
  }

  @Test
  @DisplayName("Вход с поддельным _csrf при живой сессии запрещён с 403")
  void forbidsLoginWithForgedCsrf() {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    loginCsrf(cookies);
    assertThat(api.login("rfr-forged-csrf-2f6a", "rfr_forged_9b31", "rfr-pw-8e05", cookies))
        .hasStatus(403)
        .hasHeaderContaining("Content-Type", "text/html");
  }

  @Test
  @DisplayName("Вход с _csrf чужой сессии без её JSESSIONID запрещён с 403")
  void forbidsLoginWithCsrfOfAnotherSession() {
    assertThat(
        api.login(
            loginCsrf(new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))),
            "rfr_foreign_6d84",
            "rfr-pw-0a3f",
            new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        )
    )
        .hasStatus(403)
        .hasHeaderContaining("Content-Type", "text/html");
  }

  @Test
  @DisplayName("Регистрация без _csrf запрещена с 403")
  void forbidsRegistrationWithoutCsrf() {
    TestUser user = TestUser.unique();
    try (var registration = SingleUserFixture.forRegistration(user)) {
      CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
      api.registerPage(cookies).body();
      assertThat(api.register(null, user.username(), user.password(), user.password(), cookies))
          .hasStatus(403)
          .hasHeaderContaining("Content-Type", "text/html");
    }
  }

  @Test
  @DisplayName("Регистрация с _csrf чужой сессии без её JSESSIONID запрещена с 403")
  void forbidsRegistrationWithCsrfOfAnotherSession() {
    TestUser user = TestUser.unique();
    try (var registration = SingleUserFixture.forRegistration(user)) {
      assertThat(
          api.register(
              new CsrfToken(api.registerPage(new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))).body()).value(),
              user.username(),
              user.password(),
              user.password(),
              new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
          )
      )
          .hasStatus(403)
          .hasHeaderContaining("Content-Type", "text/html");
    }
  }

  @Test
  @DisplayName("Авторизация с несуществующим JSESSIONID уводит на страницу входа")
  void sendsStaleSessionToLogin() {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    cookies.saveFromResponse(
        HttpUrl.get(TestConfig.authUrl()),
        List.of(new Cookie.Builder().name("JSESSIONID").value("RFRSTALESESSION7C1B").hostOnlyDomain(HttpUrl.get(TestConfig.authUrl()).host()).path("/").build())
    );
    assertThat(
        api.authorize("code", "client", "openid", TestConfig.frontUrl() + "/authorized", new Pkce().challenge(), "S256", null, cookies)
    )
        .redirectsTo(TestConfig.authUrl() + "/login")
        .matchesSpec(spec);
  }

  private String loginCsrf(CookieJar cookies) {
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
