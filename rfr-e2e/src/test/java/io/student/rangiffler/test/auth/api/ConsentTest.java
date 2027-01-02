package io.student.rangiffler.test.auth.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.student.rangiffler.auth.AuthApi;
import io.student.rangiffler.auth.HiddenField;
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
@DisplayName("API rfr-auth: согласие на scope profile")
class ConsentTest {
  private final AuthApi api = new HttpClients(TestConfig.authUrl() + "/", false, new TaggedCookies()).api(AuthApi.class);
  private final OpenApiSpec spec = new OpenApiSpec("openapi/rfr-auth.yaml");

  @Test
  @DisplayName("Запрос scope profile показывает вошедшему пользователю экран согласия")
  void asksConsentForProfileScope(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    OAuthLogin.authorized(api, user, new Pkce(), "st-c1a7", cookies);
    assertThat(
        api.authorize(
            "code",
            "client",
            "openid profile",
            TestConfig.frontUrl() + "/authorized",
            new Pkce().challenge(),
            "S256",
            "st-c2f0",
            cookies
        )
    )
        .hasStatus(200)
        .hasBodyContaining("value=\"profile\"")
        .matchesSpec(spec);
  }

  @Test
  @DisplayName("Согласие на profile возвращает клиенту код и state исходного запроса")
  void returnsCodeAfterConsent(@User TestUser user) {
    CookieJar cookies = new JavaNetCookieJar(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
    OAuthLogin.authorized(api, user, new Pkce(), "st-d84e", cookies);
    String consent = api.authorize(
        "code",
        "client",
        "openid profile",
        TestConfig.frontUrl() + "/authorized",
        new Pkce().challenge(),
        "S256",
        "st-e3b9",
        cookies
    ).body();
    assertThat(api.consent("client", new HiddenField(consent, "state").value(), "profile", cookies))
        .hasStatus(302)
        .hasLocationParameter("state", "st-e3b9")
        .matchesSpec(spec);
  }
}
