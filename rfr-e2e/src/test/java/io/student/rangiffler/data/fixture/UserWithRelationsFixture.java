package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.TearDown;
import io.student.rangiffler.data.TestUser;
import java.util.ArrayList;
import java.util.List;

public final class UserWithRelationsFixture implements UserFixture {
  private final UserFixture origin;
  private final Relation relation;
  private final int count;
  private final List<UserFixture> related = new ArrayList<>();

  public UserWithRelationsFixture(UserFixture origin, Relation relation, int count) {
    this.origin = origin;
    this.relation = relation;
    this.count = count;
  }

  @Override
  public TestUser user() {
    return relation.withUsers(origin.user(), related.stream().map(UserFixture::user).toList());
  }

  @Override
  public void create() {
    origin.create();
    String username = origin.user().username();
    for (int index = 0; index < count; index++) {
      UserFixture other = new SingleUserFixture(TestUser.unique());
      related.add(other);
      other.create();
      relation.friendship(username, other.user().username()).create();
    }
  }

  @Override
  public void close() {
    new TearDown()
        .withEach(related.reversed(), UserFixture::close)
        .with(origin::close)
        .run();
  }
}
