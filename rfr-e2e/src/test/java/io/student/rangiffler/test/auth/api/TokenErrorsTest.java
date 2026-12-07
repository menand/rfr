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
import okhttp3.HttpUrl;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: ошибки /oauth2/token")
class TokenErrorsTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Неизвестный код авторизации отклоняется с invalid_grant")
  void rejectsUnknownCode() {
    assertThat(
        api.token("rfr-unknown-code-91c2", TestConfig.frontUrl() + "/authorized", new Pkce().verifier(), "authorization_code", "client")
    )
        .hasStatus(400)
        .hasJsonPath("$.error", "invalid_grant")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Код с чужим code_verifier отклоняется с invalid_grant")
  void rejectsForeignVerifier(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(
        api.token(code(user, new Pkce(), cookies), TestConfig.frontUrl() + "/authorized", new Pkce().verifier(), "authorization_code", "client")
    )
        .hasStatus(400)
        .hasJsonPath("$.error", "invalid_grant")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Код с другим redirect_uri отклоняется с invalid_grant")
  void rejectsForeignRedirectUri(@User TestUser user) {
    Pkce pkce = new Pkce();
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    assertThat(
        api.token(code(user, pkce, cookies), TestConfig.frontUrl() + "/elsewhere-58", pkce.verifier(), "authorization_code", "client")
    )
        .hasStatus(400)
        .hasJsonPath("$.error", "invalid_grant")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Повторный обмен уже использованного кода отклоняется с invalid_grant")
  void rejectsReusedCode(@User TestUser user) {
    Pkce pkce = new Pkce();
    String code = code(user, pkce, new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL)));
    api.token(code, TestConfig.frontUrl() + "/authorized", pkce.verifier(), "authorization_code", "client").body();
    assertThat(
        api.token(code, TestConfig.frontUrl() + "/authorized", pkce.verifier(), "authorization_code", "client")
    )
        .hasStatus(400)
        .hasJsonPath("$.error", "invalid_grant")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Неизвестный client_id отклоняется с invalid_client")
  void rejectsUnknownClient() {
    assertThat(
        api.token("rfr-unknown-code-3a77", TestConfig.frontUrl() + "/authorized", new Pkce().verifier(), "authorization_code", "rfr-unknown-client-4d1e")
    )
        .hasStatus(401)
        .hasJsonPath("$.error", "invalid_client")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Запрос без client_id отклоняется с invalid_request")
  void rejectsMissingClientId() {
    assertThat(
        api.token("rfr-unknown-code-0c5b", TestConfig.frontUrl() + "/authorized", new Pkce().verifier(), "authorization_code", null)
    )
        .hasStatus(400)
        .hasJsonPath("$.error", "invalid_request")
        .matchesSpec(spec);
  }

  @Test
  @Disabled("Черновик docs/issues/rfr-auth-public-client-401-without-body.md: 401 без тела invalid_client")
  @DisplayName("Публичный клиент без code_verifier не аутентифицируется и получает 401")
  void rejectsMissingVerifier() {
    assertThat(
        api.token("rfr-unknown-code-e604", TestConfig.frontUrl() + "/authorized", null, "authorization_code", "client")
    )
        .hasStatus(401)
        .matchesSpec(spec);
  }

  private String code(TestUser user, Pkce pkce, CookieJar cookies) {
    HttpUrl login = api.authorize("code", "client", "openid", TestConfig.frontUrl() + "/authorized", pkce.challenge(), "S256", null, cookies)
        .redirect();
    HttpUrl authorization = api.login(
        new CsrfToken(api.page(login.toString(), cookies).body()).value(),
        user.username(),
        user.password(),
        cookies
    ).redirect();
    return api.page(authorization.toString(), cookies).redirect().queryParameter("code");
  }
}
