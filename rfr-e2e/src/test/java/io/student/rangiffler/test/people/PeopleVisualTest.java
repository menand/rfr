package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("People: скриншоты вкладки Friends")
class PeopleVisualTest {
  @Nested
  @Theme(Theme.Mode.LIGHT)
  @DisplayName("Светлая тема")
  class Light {
    @Test
    @DisplayName("Таблица друзей совпадает с эталоном")
    void friendsMatchBaseline(Page page, GqlStubs stubs, @ApiLogin @User TestUser user) {
      friends(page, stubs, "people-friends-light");
    }
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  @DisplayName("Тёмная тема")
  class Dark {
    @Test
    @DisplayName("Таблица друзей совпадает с эталоном")
    void friendsMatchBaseline(Page page, GqlStubs stubs, @ApiLogin @User TestUser user) {
      friends(page, stubs, "people-friends-dark");
    }
  }

  private void friends(Page page, GqlStubs stubs, String baseline) {
    stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
    new PeoplePage(page).open()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of("gql_stub_friend"))
        .checkThatScreenshot(baseline);
  }
}
