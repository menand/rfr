package io.student.rangiffler.session.fixture;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TearDown;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.session.TokenLogin;
import io.student.rangiffler.ui.page.MainPage;
import java.util.Optional;

public final class UserSessionFixture implements SessionFixture<UserSession> {
  private final BrowserContext context;
  private final Optional<GqlStubs> stubs;
  private final TestUser user;
  private MainPage signedIn;

  public UserSessionFixture(BrowserContext context, TestUser user, Optional<GqlStubs> stubs) {
    this.context = context;
    this.user = user;
    this.stubs = stubs;
  }

  @Override
  public UserSession session() {
    if (signedIn == null) {
      throw new IllegalStateException("User session of " + user.username() + " was not created");
    }
    return new UserSession(user, signedIn, stubs);
  }

  @Override
  public void create() {
    Page page = context.newPage();
    new TokenLogin(user).signIn(page);
    signedIn = new MainPage(page).open().checkThatAddPhotoAvailable();
  }

  @Override
  public void close() {
    new TearDown()
        .with(() -> stubs.ifPresent(GqlStubs::close))
        .with(context::close)
        .run();
  }
}
