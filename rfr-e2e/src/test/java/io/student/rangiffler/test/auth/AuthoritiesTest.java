package io.student.rangiffler.test.auth;

import io.student.rangiffler.api.GqlResponse;
import io.student.rangiffler.api.GraphQlClient;
import io.student.rangiffler.auth.TokenClaims;
import io.student.rangiffler.auth.client.OAuthClient;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.AuthorityGrant;
import io.student.rangiffler.jupiter.annotation.ApiTest;
import io.student.rangiffler.jupiter.annotation.User;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.student.rangiffler.domain.Authority.READ;
import static io.student.rangiffler.domain.Authority.WRITE;
import static org.junit.jupiter.api.Assertions.*;

@ApiTest
class AuthoritiesTest {
  private static final String PROFILE = "query { user { username } }";
  private static final String UPDATE = "mutation { user(input: {firstname: \"Alex\"}) { firstname } }";
  private final GraphQlClient api = new GraphQlClient();

  @Test
  void readOnlyTokenContainsOnlyRead(@User(authorities = READ) TestUser user) {
    assertEquals(List.of("read"), new TokenClaims(login(user)).authorities());
  }

  @Test
  void readOnlyUserReadsOwnProfile(@User(authorities = READ) TestUser user) {
    GqlResponse response = api.execute(login(user), PROFILE);
    assertEquals(200, response.status());
    assertFalse(response.hasErrors());
    assertEquals(user.username(), response.data().at("/user/username").asString());
  }

  @Test
  void readOnlyUserCannotUpdateProfile(@User(authorities = READ) TestUser user) {
    assertForbidden(api.execute(login(user), UPDATE));
  }

  @Test
  void writeOnlyUserCanUpdateButCannotRead(@User(authorities = WRITE) TestUser user) {
    String token = login(user);
    assertForbidden(api.execute(token, PROFILE));
    assertUpdated(api.execute(token, UPDATE));
  }

  @ParameterizedTest
  @ValueSource(strings = {PROFILE, UPDATE})
  void noAuthoritiesDenyBothOperations(String operation, @User(authorities = {}) TestUser user) {
    assertForbidden(api.execute(login(user), operation));
  }

  @Test
  void anonymousQueryIsUnauthorized() {
    GqlResponse response = api.execute(null, PROFILE);
    assertEquals(200, response.status());
    assertEquals(Optional.of("UNAUTHORIZED"), response.classification());
  }

  @Test
  void idTokenIsRejectedForWrongAudience(@User TestUser user) {
    String idToken = new OAuthClient().login(user.username(), user.password()).idToken();
    GqlResponse response = api.execute(idToken, PROFILE);
    assertEquals(401, response.status());
    String challenge = response.wwwAuthenticate();
    assertTrue(challenge.startsWith("Bearer "), challenge);
    assertTrue(challenge.contains("error=\"invalid_token\""), challenge);
    assertTrue(challenge.contains("aud claim"), challenge);
  }

  @Test
  void issuedTokenRetainsWriteAfterRemoval(@User TestUser user) {
    String token = login(user);
    removeWrite(user);
    assertUpdated(api.execute(token, UPDATE));
  }

  @Test
  void freshLoginLosesWriteAfterRemoval(@User TestUser user) {
    assertTrue(new TokenClaims(login(user)).authorities().contains("write"));
    removeWrite(user);
    assertForbidden(api.execute(login(user), UPDATE));
  }

  private String login(TestUser user) {
    return new OAuthClient().login(user.username(), user.password()).accessToken();
  }

  private void removeWrite(TestUser user) {
    AuthorityGrant write = new AuthorityGrant(user.username(), WRITE);
    assertTrue(write.exists());
    write.delete();
    assertFalse(write.exists());
  }

  private void assertUpdated(GqlResponse response) {
    assertEquals(200, response.status());
    assertFalse(response.hasErrors());
    assertEquals("Alex", response.data().at("/user/firstname").asString());
  }

  private void assertForbidden(GqlResponse response) {
    assertEquals(200, response.status());
    assertEquals(Optional.of("FORBIDDEN"), response.classification());
    assertTrue(response.data().isNull());
  }
}
