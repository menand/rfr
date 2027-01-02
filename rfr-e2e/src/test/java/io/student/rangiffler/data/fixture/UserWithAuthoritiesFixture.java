package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.AuthorityGrant;
import io.student.rangiffler.domain.Authority;
import java.util.Set;

public final class UserWithAuthoritiesFixture implements UserFixture {
  private final UserFixture origin;
  private final Set<Authority> authorities;

  public UserWithAuthoritiesFixture(UserFixture origin, Set<Authority> authorities) {
    this.origin = origin;
    this.authorities = Set.copyOf(authorities);
  }

  @Override
  public TestUser user() {
    return origin.user();
  }

  @Override
  public void create() {
    origin.create();
    for (Authority authority : Authority.values()) {
      if (!authorities.contains(authority)) {
        new AuthorityGrant(user().username(), authority).delete();
      }
    }
  }

  @Override
  public void close() {
    origin.close();
  }
}
