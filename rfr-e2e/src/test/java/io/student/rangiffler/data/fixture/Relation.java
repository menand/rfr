package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.Friendship;
import io.student.rangiffler.data.db.FriendshipStatus;
import java.util.List;

public enum Relation {
  FRIEND,
  INCOME_INVITATION,
  OUTCOME_INVITATION;

  Friendship friendship(String user, String other) {
    return switch (this) {
      case FRIEND -> new Friendship(user, other, FriendshipStatus.ACCEPTED);
      case INCOME_INVITATION -> new Friendship(other, user, FriendshipStatus.PENDING);
      case OUTCOME_INVITATION -> new Friendship(user, other, FriendshipStatus.PENDING);
    };
  }

  TestUser withUsers(TestUser user, List<TestUser> others) {
    return switch (this) {
      case FRIEND -> user.withFriends(others);
      case INCOME_INVITATION -> user.withIncomeInvitations(others);
      case OUTCOME_INVITATION -> user.withOutcomeInvitations(others);
    };
  }
}
