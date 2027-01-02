package io.student.rangiffler.data;

import io.student.rangiffler.data.fixture.Relation;
import io.student.rangiffler.data.fixture.SingleUserFixture;
import io.student.rangiffler.data.fixture.UserFixture;
import io.student.rangiffler.data.fixture.UserWithAuthoritiesFixture;
import io.student.rangiffler.data.fixture.UserWithRelationsFixture;
import io.student.rangiffler.domain.Authority;
import io.student.rangiffler.jupiter.annotation.User;
import java.util.Set;

public record UserRequest(int friends, int incomeInvitations, int outcomeInvitations, Set<Authority> authorities) {
  public UserRequest(User user) {
    this(user.friends(), user.incomeInvitations(), user.outcomeInvitations(), Set.of(user.authorities()));
  }

  public UserRequest {
    authorities = Set.copyOf(authorities);
    if (friends < 0) {
      throw new IllegalArgumentException("Friends count must be non-negative, got " + friends);
    }
    if (incomeInvitations < 0) {
      throw new IllegalArgumentException("Income invitations count must be non-negative, got " + incomeInvitations);
    }
    if (outcomeInvitations < 0) {
      throw new IllegalArgumentException("Outcome invitations count must be non-negative, got " + outcomeInvitations);
    }
  }

  public UserFixture fixture() {
    UserFixture fixture = new SingleUserFixture(TestUser.unique());
    if (!authorities.equals(Set.of(Authority.READ, Authority.WRITE))) {
      fixture = new UserWithAuthoritiesFixture(fixture, authorities);
    }
    if (friends > 0) {
      fixture = new UserWithRelationsFixture(fixture, Relation.FRIEND, friends);
    }
    if (incomeInvitations > 0) {
      fixture = new UserWithRelationsFixture(fixture, Relation.INCOME_INVITATION, incomeInvitations);
    }
    if (outcomeInvitations > 0) {
      fixture = new UserWithRelationsFixture(fixture, Relation.OUTCOME_INVITATION, outcomeInvitations);
    }
    return fixture;
  }
}
