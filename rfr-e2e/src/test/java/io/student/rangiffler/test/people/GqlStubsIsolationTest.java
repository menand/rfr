package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Изоляция стабов GetFriends")
class GqlStubsIsolationTest {
  private static final String FRIENDS = "gql/get-friends-with-stub-friend.json";

  @Test
  @DisplayName("Стаб сессии меняет список друзей только у Боба")
  void sessionStubStaysInSession(Page page, @ApiLogin @User(friends = 1) TestUser alice,
                                 @Session(useStubs = true) @User(friends = 1) UserSession bob) {
    bob.stubs().orElseThrow().shouldReturnBody("GetFriends", FRIENDS);
    bob.mainPage().clickPeople().openTab(PeopleTab.FRIENDS).table()
        .checkThatPeople(List.of("gql_stub_friend"));
    new PeoplePage(page).open().openTab(PeopleTab.FRIENDS).table()
        .checkThatPeople(List.of(alice.friends().getFirst().username()));
  }

  @Test
  @DisplayName("Алиса видит подмену, пока Боб ждёт своих настоящих друзей")
  void mainStubStaysInMainContext(Page page, GqlStubs stubs, @ApiLogin @User(friends = 1) TestUser alice,
                                  @Session(useStubs = true) @User(friends = 1) UserSession bob) {
    stubs.shouldReturnBody("GetFriends", FRIENDS);
    HeldOperation held = bob.stubs().orElseThrow().hold("GetFriends");
    PeoplePage people;
    try {
      people = bob.mainPage().clickPeople().openTab(PeopleTab.FRIENDS);
      people.table().checkThatLoaderShown();
      new PeoplePage(page).open().openTab(PeopleTab.FRIENDS).table()
          .checkThatPeople(List.of("gql_stub_friend"));
    } finally {
      held.release();
    }
    people.table().checkThatPeople(List.of(bob.user().friends().getFirst().username()));
  }
}
