package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: ошибки /userinfo")
class UserinfoErrorsTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Испорченный Bearer-токен отклоняется с invalid_token в WWW-Authenticate")
  void rejectsMalformedToken() {
    assertThat(api.userinfo("Bearer rfr-malformed-3c8e"))
        .hasStatus(401)
        .hasHeaderContaining("WWW-Authenticate", "error=\"invalid_token\"")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Запрос без Bearer-токена получает 401 с вызовом Bearer")
  void rejectsMissingToken() {
    assertThat(api.userinfo(null))
        .hasStatus(401)
        .hasHeaderContaining("WWW-Authenticate", "Bearer")
        .matchesSpec(spec);
  }
}
