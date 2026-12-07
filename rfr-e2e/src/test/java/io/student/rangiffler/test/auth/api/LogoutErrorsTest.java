package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;

import java.net.CookieManager;
import java.net.CookiePolicy;

import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: ошибки /connect/logout")
class LogoutErrorsTest {
  private final AuthApi api = new HttpClients(
      TestConfig.authUrl() + "/",
      false,
      new TaggedCookies()
  ).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Испорченный id_token_hint получает страницу ошибки 400")
  void rejectsMalformedIdTokenHint() {
    assertThat(
        api.logout(
            "rfr-malformed-hint-e21f",
            TestConfig.frontUrl() + "/logout",
            null,
            new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        )
    )
        .hasStatus(400)
        .hasBodyContaining("Error | Rangiffler")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Выход без id_token_hint и сессии получает страницу ошибки 400")
  void rejectsLogoutWithoutHint() {
    assertThat(api.logout(null, null, null, new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))))
        .hasStatus(400)
        .hasBodyContaining("Error | Rangiffler")
        .matchesSpec(spec);
  }
}
