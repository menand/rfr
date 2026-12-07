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
@DisplayName("API rfr-auth: выход RP-Initiated Logout")
class LogoutTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Выход с id_token_hint возвращает на post_logout_redirect_uri с state")
  void redirectsToPostLogoutUriWithState(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(
        api.logout(
            OAuthLogin.tokens(api, user, cookies).idToken(),
            TestConfig.frontUrl() + "/logout",
            "lo-3e9d",
            cookies
        )
    )
        .redirectsTo(TestConfig.frontUrl() + "/logout?state=lo-3e9d")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("После выхода сессия rfr-auth закрыта и авторизация снова требует входа")
  void endsAuthServerSession(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    api.logout(OAuthLogin.tokens(api, user, cookies).idToken(), TestConfig.frontUrl() + "/logout", "lo-71c4", cookies)
        .redirect();
    assertThat(
        api.authorize(
            "code",
            "client",
            "openid",
            TestConfig.frontUrl() + "/authorized",
            new Pkce().challenge(),
            "S256",
            "st-after-logout-60",
            cookies
        )
    )
        .redirectsTo(TestConfig.authUrl() + "/login")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Выход с id_token_hint без сессии всё равно возвращает на post_logout_redirect_uri")
  void redirectsWithoutSession(@User TestUser user) {
    assertThat(
        api.logout(
            OAuthLogin.tokens(api, user, new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))).idToken(),
            TestConfig.frontUrl() + "/logout",
            "lo-a50e",
            new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        )
    )
        .redirectsTo(TestConfig.frontUrl() + "/logout?state=lo-a50e")
        .matchesSpec(spec);
  }
}
