package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("People — Friends")
class FriendsTabTest {
  @Test
  @DisplayName("В списке только друг основного пользователя")
  void listsOnlyFriends(Page page,
                        @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user,
                        @User(friends = 1) TestUser outsider) {
    PeopleLogin.open(page, user).openTab(PeopleTab.FRIENDS).table()
        .checkThatPeople(List.of(user.friends().getFirst().username()));
  }

  @Test
  @DisplayName("У друга есть только кнопка Remove")
  void friendOffersOnlyRemove(Page page, @User(friends = 1) TestUser user) {
    String username = user.friends().getFirst().username();
    PeopleLogin.open(page, user).openTab(PeopleTab.FRIENDS).table()
        .row(username).checkThatStatus(FriendStatus.FRIEND);
  }

  @Test
  @DisplayName("Строка друга совпадает с ARIA-снимком")
  void friendRowMatchesAriaSnapshot(Page page, @User(friends = 1) TestUser user) {
    PeopleLogin.open(page, user)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .row(user.friends().getFirst().username())
        .checkThatAriaSnapshot("Russian Federation", FriendStatus.FRIEND);
  }

  @Test
  @DisplayName("Без друзей вкладка пуста")
  void showsEmptyStateWithoutFriends(Page page, @User TestUser user) {
    PeopleLogin.open(page, user).openTab(PeopleTab.FRIENDS).table()
        .checkThatEmpty();
  }
}
