package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.Pkce;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.util.stream.Stream;
import okhttp3.java.net.cookiejar.JavaNetCookieJar;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ApiTest
@DisplayName("API rfr-auth: ошибки /oauth2/authorize")
class AuthorizeErrorsTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  static Stream<Arguments> rejectedClients() {
    return Stream.of(
        Arguments.of("без client_id", "code", null, TestConfig.frontUrl() + "/authorized"),
        Arguments.of("неизвестный client_id", "code", "rfr-unknown-client-6e1f", TestConfig.frontUrl() + "/authorized"),
        Arguments.of("чужой redirect_uri", "code", "client", "http://evil.example/callback-93"),
        Arguments.of("response_type=token", "token", "client", TestConfig.frontUrl() + "/authorized")
    );
  }

  static Stream<Arguments> redirectedErrors() {
    return Stream.of(
        Arguments.of("без code_challenge", "openid", null, null, "invalid_request"),
        Arguments.of("code_challenge_method=plain", "openid", new Pkce().challenge(), "plain", "invalid_request"),
        Arguments.of("неизвестный scope", "rfr-admin-scope", new Pkce().challenge(), "S256", "invalid_scope")
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("rejectedClients")
  @DisplayName("Запрос с непроверенным клиентом или redirect_uri получает страницу ошибки 400 без редиректа")
  void rejectsUnverifiedClientWithErrorPage(String title, String responseType, String clientId, String redirectUri) {
    assertThat(
        api.authorize(
            responseType,
            clientId,
            "openid",
            redirectUri,
            new Pkce().challenge(),
            "S256",
            null,
            new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        )
    )
        .hasStatus(400)
        .hasBodyContaining("Error | Rangiffler")
        .matchesSpec(spec);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("redirectedErrors")
  @DisplayName("Ошибка параметров проверенного клиента уходит на redirect_uri в параметре error")
  void redirectsParameterErrorToClient(String title, String scope, String challenge, String method, String error) {
    assertThat(
        api.authorize(
            "code",
            "client",
            scope,
            TestConfig.frontUrl() + "/authorized",
            challenge,
            method,
            null,
            new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
        )
    )
        .hasStatus(302)
        .hasLocationParameter("error", error)
        .matchesSpec(spec);
  }
}
