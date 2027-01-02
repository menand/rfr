package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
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
@DisplayName("API rfr-auth: authorization code с PKCE")
class AuthorizationCodeFlowTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Авторизация без сессии уводит на страницу входа")
  void redirectsToLoginWithoutSession() {
    assertThat(
        api.authorize(
            "code",
            "client",
            "openid",
            TestConfig.frontUrl() + "/authorized",
            new Pkce().challenge(),
            "S256",
            "st-1f4a",
            new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        )
    )
        .redirectsTo(TestConfig.authUrl() + "/login")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Страница входа для сохранённого запроса авторизации отдаёт форму с _csrf")
  void showsLoginFormForAuthorizationRequest() {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(
        api.page(
            api.authorize(
                "code",
                "client",
                "openid",
                TestConfig.frontUrl() + "/authorized",
                new Pkce().challenge(),
                "S256",
                "st-7c20",
                cookies
            ).redirect().toString(),
            cookies
        )
    )
        .hasStatus(200)
        .hasBodyContaining("name=\"_csrf\"")
        .hasHeaderContaining("Content-Type", "text/html");
  }

  @Test
  @DisplayName("Вход с верным паролем возвращает к сохранённому запросу авторизации")
  void resumesAuthorizationRequestAfterLogin(@User TestUser user) {
    Pkce pkce = new Pkce();
    assertThat(
        OAuthLogin.login(api, user, pkce, "st-93be", new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL)))
    )
        .hasStatus(302)
        .hasLocationParameter("code_challenge", pkce.challenge());
  }

  @Test
  @DisplayName("Запрос авторизации после входа возвращает клиенту код и его state")
  void returnsCodeWithStateToClient(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(
        api.page(
            OAuthLogin.login(api, user, new Pkce(), "st-5ad8", cookies).redirect().toString(),
            cookies
        )
    )
        .hasStatus(302)
        .hasLocationParameter("state", "st-5ad8")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Код с верным code_verifier обменивается на access и id token")
  void exchangesCodeForTokens(@User TestUser user) {
    Pkce pkce = new Pkce();
    assertThat(
        api.token(
            OAuthLogin.authorized(
                api,
                user,
                pkce,
                "st-0e61",
                new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            ).queryParameter("code"),
            TestConfig.frontUrl() + "/authorized",
            pkce.verifier(),
            "authorization_code",
            "client"
        )
    )
        .hasStatus(200)
        .hasJsonPath("$.token_type", "Bearer")
        .hasJsonPath("$.scope", "openid")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Живая сессия получает код без повторного входа")
  void issuesCodeForLiveSessionWithoutLogin(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    OAuthLogin.authorized(api, user, new Pkce(), "st-first-28", cookies);
    assertThat(
        api.authorize(
            "code",
            "client",
            "openid",
            TestConfig.frontUrl() + "/authorized",
            new Pkce().challenge(),
            "S256",
            "st-second-b4",
            cookies
        )
    )
        .hasStatus(302)
        .hasLocationParameter("state", "st-second-b4")
        .matchesSpec(spec);
  }
}
