package io.student.rangiffler.test.auth;

import io.student.rangiffler.auth.TokenClaims;
import io.student.rangiffler.auth.Tokens;
import io.student.rangiffler.auth.client.OAuthClient;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import io.student.rangiffler.jupiter.annotation.User;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@ApiTest
class TokenClaimsTest {
  @Test
  void accessTokenIdentifiesUserAndApi(@User TestUser user) {
    TokenClaims access = new TokenClaims(login(user).accessToken());
    assertEquals(user.username(), access.subject());
    assertEquals(List.of("rangiffler-api"), access.audience());
    assertEquals(Set.of("read", "write"), Set.copyOf(access.authorities()));
  }

  @Test
  void accessTokenLivesThirtyMinutes(@User TestUser user) {
    assertEquals(Duration.ofMinutes(30), new TokenClaims(login(user).accessToken()).lifetime());
  }

  @Test
  void idTokenTargetsFrontWithoutAuthorities(@User TestUser user) {
    TokenClaims id = new TokenClaims(login(user).idToken());
    assertEquals(List.of("client"), id.audience());
    assertFalse(id.hasAuthorities());
    assertTrue(id.authorities().isEmpty());
  }

  private Tokens login(TestUser user) {
    return new OAuthClient().login(user.username(), user.password());
  }
}
