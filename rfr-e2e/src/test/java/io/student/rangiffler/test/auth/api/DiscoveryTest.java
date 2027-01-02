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
@DisplayName("API rfr-auth: discovery и ключи")
class DiscoveryTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @Disabled("Черновик docs/issues/rfr-auth-discovery-without-none-auth-method.md: discovery не объявляет метод аутентификации клиента none")
  @DisplayName("Метаданные OpenID Connect называют rfr-auth издателем")
  void publishesOpenIdProviderMetadata() {
    assertThat(api.openidConfiguration())
        .hasStatus(200)
        .hasJsonPath("$.issuer", TestConfig.authUrl())
        .matchesSpec(spec);
  }

  @Test
  @Disabled("Черновик docs/issues/rfr-auth-discovery-without-none-auth-method.md: discovery не объявляет метод аутентификации клиента none")
  @DisplayName("Метаданные сервера авторизации RFC 8414 называют rfr-auth издателем")
  void publishesAuthorizationServerMetadata() {
    assertThat(api.authorizationServerMetadata())
        .hasStatus(200)
        .hasJsonPath("$.issuer", TestConfig.authUrl())
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("JWKS публикует RSA-ключ подписи токенов")
  void publishesSigningKeys() {
    assertThat(api.jwks())
        .hasStatus(200)
        .matchesSpec(spec);
  }
}
