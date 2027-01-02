package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.http.HttpClients;
import io.student.rangiffler.http.OpenApiSpec;
import io.student.rangiffler.http.TaggedCookies;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@ApiTest
@DisplayName("API rfr-auth: ошибки /oauth2/revoke")
class RevokeErrorsTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @Disabled("#16 При отсутствии token сервер отвечает invalid_grant вместо invalid_request")
  @DisplayName("Отзыв без обязательного параметра token возвращает invalid_request")
  void rejectsMissingToken() {
    assertThat(api.revoke(null, "access_token", "client"))
        .hasStatus(400)
        .hasJsonPath("$.error", "invalid_request")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Отзыв неизвестного токена отвечает 200, как требует RFC 7009")
  void acceptsUnknownToken() {
    assertThat(api.revoke("rfr-unknown-token-0b7d", "access_token", "client"))
        .hasStatus(200)
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Неизвестный client_id отклоняется с invalid_client")
  void rejectsUnknownClient() {
    assertThat(api.revoke("rfr-unknown-token-61e3", "access_token", "rfr-unknown-client-5a90"))
        .hasStatus(401)
        .hasJsonPath("$.error", "invalid_client")
        .matchesSpec(spec);
  }

  @Test
  @Disabled("Черновик docs/issues/rfr-auth-public-client-401-without-body.md: 401 без тела invalid_client")
  @DisplayName("Отзыв без client_id не аутентифицирует клиента и получает 401")
  void rejectsMissingClientId() {
    assertThat(api.revoke("rfr-unknown-token-c218", "access_token", null))
        .hasStatus(401)
        .matchesSpec(spec);
  }
}
