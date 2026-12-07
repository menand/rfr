package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.ApiLogin;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlErrorType;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Ошибка бэкенда на действии с дружбой")
class FriendshipActionErrorTest {
  @Test
  @DisplayName("BAD_REQUEST на Add показывает текст сервера и оставляет пользователя не другом")
  void badRequestShowsServerText(Page page, GqlStubs stubs, @ApiLogin @User TestUser erin, @User TestUser frank) {
    String text = "Invitation to " + frank.username() + " refused " + UUID.randomUUID();
    stubs.error("FriendshipAction", GqlErrorType.BAD_REQUEST, text);
    PeoplePage people = new PeoplePage(page).open()
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(frank.username());
    people.table().row(frank.username()).clickAdd();
    people.checkThatNotification(text);
    people.table().row(frank.username()).checkThatStatus(FriendStatus.NOT_FRIEND);
  }

  @Test
  @DisplayName("INTERNAL_ERROR на Add показывает общий текст фронта и оставляет пользователя не другом")
  void internalErrorShowsFrontText(Page page, GqlStubs stubs, @ApiLogin @User TestUser grace, @User TestUser heidi) {
    stubs.error("FriendshipAction", GqlErrorType.INTERNAL_ERROR, "Stack overflow at " + UUID.randomUUID());
    PeoplePage people = new PeoplePage(page).open()
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(heidi.username());
    people.table().row(heidi.username()).clickAdd();
    people.checkThatNotification(Notification.INVITATION_NOT_SENT);
    people.table().row(heidi.username()).checkThatStatus(FriendStatus.NOT_FRIEND);
  }
}
