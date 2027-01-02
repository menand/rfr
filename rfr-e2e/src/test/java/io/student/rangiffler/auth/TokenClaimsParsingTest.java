package io.student.rangiffler.auth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenClaimsParsingTest {
  @Test
  void audienceCanBeSingleOrMultiple() {
    assertEquals(List.of("client"), claims("\"client\"").audience());
    assertEquals(List.of("one", "two"), claims("[\"one\",\"two\"]").audience());
  }

  @Test
  void invalidPartsDoNotExposeToken() {
    var failure = assertThrows(IllegalStateException.class, () -> new TokenClaims("secret.jwt.extra."));
    assertFalse(failure.getMessage().contains("secret"));
    assertThrows(IllegalStateException.class, () -> new TokenClaims("a.b"));
  }

  private TokenClaims claims(String audience) {
    String json = "{\"aud\":" + audience + "}";
    String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    return new TokenClaims("header." + payload + ".signature");
  }
}
