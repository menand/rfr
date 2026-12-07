package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.PeoplePage;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Изоляция стабов GraphQL между контекстами")
class GqlStubsIsolationTest {
  @Test
  @DisplayName("Стаб сессии подменяет друзей только в сессии")
  void sessionStubStaysInSession(Page page,
                                 @ApiLogin @User(friends = 1) TestUser alice,
                                 @Session(useStubs = true) @User(friends = 1) UserSession bob) {
    bob.stubs().orElseThrow().shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
    bob.mainPage()
        .clickPeople()
        .table()
        .checkThatPeople(List.of("gql_stub_friend"));
    new PeoplePage(page).open()
        .table()
        .checkThatPeople(List.of(alice.friends().getFirst().username()));
  }

  @Test
  @DisplayName("Стаб основного контекста подменяет друзей только в основном контексте")
  void mainStubStaysInMainContext(Page page,
                                  GqlStubs stubs,
                                  @ApiLogin @User(friends = 1) TestUser carol,
                                  @Session(useStubs = true) @User(friends = 1) UserSession dave) {
    stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
    new PeoplePage(page).open()
        .table()
        .checkThatPeople(List.of("gql_stub_friend"));
    dave.mainPage()
        .clickPeople()
        .table()
        .checkThatPeople(List.of(dave.user().friends().getFirst().username()));
  }
}
