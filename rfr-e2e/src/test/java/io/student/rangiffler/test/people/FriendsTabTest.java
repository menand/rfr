package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.PeoplePage;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Вкладка Friends")
class FriendsTabTest {
  @Test
  @DisplayName("Показывает друзей и не показывает пользователей с приглашениями")
  void listsOnlyFriends(Page page,
                        @ApiLogin @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user) {
    new PeoplePage(page).open()
        .table()
        .checkThatPeople(List.of(user.friends().getFirst().username()));
  }

  @Test
  @DisplayName("У друга единственная кнопка Remove")
  void friendOffersOnlyRemove(Page page, @ApiLogin @User(friends = 1) TestUser user) {
    new PeoplePage(page).open()
        .table()
        .row(user.friends().getFirst().username())
        .checkThatStatus(FriendStatus.FRIEND);
  }

  @Test
  @DisplayName("Строка друга совпадает с ARIA-снимком")
  void friendRowMatchesAriaSnapshot(Page page, @ApiLogin @User(friends = 1) TestUser user) {
    new PeoplePage(page).open()
        .table()
        .row(user.friends().getFirst().username())
        .checkThatAriaSnapshot("Russian Federation", FriendStatus.FRIEND);
  }

  @Test
  @DisplayName("Без друзей показывает пустое состояние")
  void showsEmptyStateWithoutFriends(Page page, @ApiLogin @User TestUser user) {
    new PeoplePage(page).open()
        .table()
        .checkThatEmpty();
  }
}
