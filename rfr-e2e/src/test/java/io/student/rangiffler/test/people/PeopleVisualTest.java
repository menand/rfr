package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.DARK;
import static io.student.rangiffler.jupiter.annotation.Theme.Mode.LIGHT;

@UiTest
@DisplayName("People: скриншоты таблицы друзей")
class PeopleVisualTest {
  @Nested
  @Theme(LIGHT)
  class Light extends Screenshots {
  }

  @Nested
  @Theme(DARK)
  class Dark extends Screenshots {
  }

  abstract class Screenshots {
    @Test
    @DisplayName("Таблица друзей совпадает с эталоном")
    void friendsMatchBaseline(Page page, GqlStubs stubs, @ApiLogin @User TestUser user) {
      stubs.shouldReturnBody("GetFriends", "gql/get-friends-with-stub-friend.json");
      new PeoplePage(page).open().table()
          .checkThatPeople(List.of("gql_stub_friend"))
          .checkThatScreenshot("people-friends-" + getClass().getAnnotation(Theme.class).value());
    }
  }
}
