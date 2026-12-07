package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.Tokens;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import io.student.rangiffler.jupiter.annotation.User;
import java.net.CookieManager;
import java.net.CookiePolicy;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: отзыв токена")
class RevokeTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Публичный клиент отзывает свой access token")
  void revokesAccessToken(@User TestUser user) {
    assertThat(
        api.revoke(
            OAuthLogin.tokens(api, user, new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))).accessToken(),
            "access_token",
            "client"
        )
    )
        .hasStatus(200)
        .matchesSpec(spec);
  }

  @Test
  @Disabled("Черновик docs/issues/spring-security-userinfo-401-without-www-authenticate.md: UserInfo отвечает 401 без WWW-Authenticate")
  @DisplayName("Отозванный access token больше не принимается UserInfo")
  void rejectsRevokedTokenAtUserinfo(@User TestUser user) {
    Tokens tokens = OAuthLogin.tokens(api, user, new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL)));
    api.revoke(tokens.accessToken(), "access_token", "client").body();
    assertThat(api.userinfo("Bearer " + tokens.accessToken()))
        .hasStatus(401)
        .hasHeaderContaining("WWW-Authenticate", "Bearer")
        .matchesSpec(spec);
  }
}
