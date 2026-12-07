package io.student.rangiffler.session.fixture;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import io.student.rangiffler.auth.client.OAuthClient;
import io.student.rangiffler.data.TearDown;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.BrowserTokens;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.LandingPage;
import io.student.rangiffler.ui.page.MainPage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class UserSessionFixture implements SessionFixture<UserSession> {
  private final BrowserContext context;
  private final TestUser user;
  private final Optional<GqlStubs> stubs;
  private final List<MainPage> signedIn = new ArrayList<>(1);

  public UserSessionFixture(BrowserContext context, TestUser user, Optional<GqlStubs> stubs) {
    this.context = context;
    this.user = user;
    this.stubs = stubs;
  }

  @Override
  public UserSession session() {
    if (signedIn.isEmpty()) {
      throw new IllegalStateException("User session of " + user.username() + " was not created");
    }
    return new UserSession(user, signedIn.getFirst(), stubs);
  }

  @Override
  public void create() {
    Page page = context.newPage();
    new LandingPage(page).open();
    new BrowserTokens(new OAuthClient().login(user.username(), user.password())).store(page);
    signedIn.add(new MainPage(page).open());
  }

  @Override
  public void close() {
    new TearDown()
        .with(() -> stubs.ifPresent(GqlStubs::close))
        .with(context::close)
        .run();
  }
}
