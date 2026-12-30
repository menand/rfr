package io.student.rangiffler.session.fixture;

import com.microsoft.playwright.BrowserContext;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.ui.page.LandingPage;

public final class GuestSessionFixture implements SessionFixture<GuestSession> {
  private final BrowserContext context;
  private LandingPage opened;

  public GuestSessionFixture(BrowserContext context) {
    this.context = context;
  }

  @Override
  public GuestSession session() {
    if (opened == null) {
      throw new IllegalStateException("Guest session was not created");
    }
    return new GuestSession(opened);
  }

  @Override
  public void create() {
    opened = new LandingPage(context.newPage()).open();
  }

  @Override
  public void close() {
    context.close();
  }
}
