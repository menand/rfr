package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: /userinfo")
class UserinfoTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("UserInfo по access token называет его владельца в sub")
  void returnsSubjectOfAccessToken(@User TestUser user) {
    assertThat(
        api.userinfo(
            "Bearer " + OAuthLogin.tokens(api, user, new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))).accessToken()
        )
    )
        .hasStatus(200)
        .hasJsonPath("$.sub", user.username())
        .matchesSpec(spec);
  }
}
