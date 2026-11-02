package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.component.Notification;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Действия с дружбой на двух сессиях")
class FriendshipActionsTest {
  @Test
  @DisplayName("Отправленная заявка появляется у адресата во входящих")
  void invitationReachesAddressee(Page page, @User TestUser alice, @Session @User UserSession bob) {
    String username = bob.user().username();
    PeoplePage people = PeopleLogin.open(page, alice)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(username);
    people.table().row(username).clickAdd();
    people.checkThatNotification(Notification.INVITATION_SENT);
    bob.mainPage()
        .clickPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .checkThatPeople(List.of(alice.username()));
  }
}
