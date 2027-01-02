package io.student.rangiffler.data.fixture;

import io.student.rangiffler.data.TearDown;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.data.db.AuthAccount;
import io.student.rangiffler.data.db.ApiProfile;

public final class SingleUserFixture implements UserFixture {
  private final TestUser user;
  private final AuthAccount account;
  private final ApiProfile profile;
  private TearDown cleanup = new TearDown();

  public static SingleUserFixture forRegistration(TestUser user) {
    var fixture = new SingleUserFixture(user);
    if (fixture.account.exists() || fixture.profile.exists()) {
      throw new IllegalStateException("Registration requires an unused username: " + user.username());
    }
    fixture.cleanup = new TearDown().with(() -> {
      if (fixture.account.matchesRegistration()) {
        fixture.profileAndAccount().run();
      }
    });
    return fixture;
  }

  public SingleUserFixture(TestUser user) {
    this(user, new AuthAccount(user.username(), user.password()), new ApiProfile(user.username()));
  }

  public SingleUserFixture(TestUser user, AuthAccount account, ApiProfile profile) {
    this.user = user;
    this.account = account;
    this.profile = profile;
  }

  @Override
  public TestUser user() {
    return user;
  }

  @Override
  public void create() {
    account.create();
    cleanup = cleanup.with(account::delete);
    profile.create();
    cleanup = profileAndAccount();
  }

  @Override
  public void close() {
    cleanup.run();
  }

  private TearDown profileAndAccount() {
    return new TearDown().with(profile::delete).with(account::delete);
  }
}
