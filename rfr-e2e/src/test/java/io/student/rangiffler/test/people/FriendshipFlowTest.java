package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.component.Notification;
import io.student.rangiffler.ui.component.PeopleAction;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Дружба двух пользователей")
class FriendshipFlowTest {
  @Test
  @DisplayName("Приглашение, принятие и удаление дружбы видят оба пользователя")
  void friendshipIsCreatedAndRemoved(Page page, @User TestUser alice, @Session @User UserSession bob) {
    String bobName = bob.user().username();
    PeoplePage alicePeople = PeopleLogin.open(page, alice)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(bobName);
    alicePeople.table().row(bobName).clickAdd().checkThatWaiting();
    PeoplePage bobPeople = bob.mainPage().clickPeople().openTab(PeopleTab.INCOME_INVITATIONS);
    bobPeople.table().row(alice.username()).checkThatActions(PeopleAction.ACCEPT, PeopleAction.DECLINE).clickAccept();
    bobPeople.checkThatNotification(Notification.INVITATION_ACCEPTED)
        .reload()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatPeople(List.of(alice.username()));
    PeoplePage aliceFriends = alicePeople.reload().openTab(PeopleTab.FRIENDS);
    aliceFriends.table().checkThatPeople(List.of(bobName)).row(bobName).clickRemove();
    aliceFriends.checkThatNotification(Notification.FRIEND_DELETED)
        .reload()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatEmpty();
    bobPeople.reload()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatEmpty();
  }
}
