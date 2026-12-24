package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.User;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("ui")
@UsePlaywright
@DisplayName("People — Friends")
class FriendsTabTest {
  @Test
  @DisplayName("В списке только друг основного пользователя")
  void listsOnlyFriends(Page page,
                        @User(friends = 1, incomeInvitations = 1, outcomeInvitations = 1) TestUser user,
                        @User(friends = 1) TestUser outsider) {
    PeopleLogin.open(page, user).clickFriends()
        .checkThatPeople(List.of(user.friends().getFirst().username()));
  }

  @Test
  @DisplayName("У друга есть только кнопка Remove")
  void friendOffersOnlyRemove(Page page, @User(friends = 1) TestUser user) {
    String username = user.friends().getFirst().username();
    PeopleLogin.open(page, user).clickFriends()
        .checkThatActionsOf(username, "Remove");
  }

  @Test
  @DisplayName("Без друзей вкладка пуста")
  void showsEmptyStateWithoutFriends(Page page, @User TestUser user) {
    PeopleLogin.open(page, user).clickFriends().checkThatNoUsers();
  }
}
