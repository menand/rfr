package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.domain.ServerMessage;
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
@DisplayName("Ошибки при отправке приглашения")
class FriendshipActionErrorTest {
  @Test
  @DisplayName("При BAD_REQUEST виден текст сервера и можно повторить Add")
  void badRequestShowsServerText(Page page, GqlStubs stubs, @User TestUser erin, @User TestUser frank) {
    ServerMessage message = new ServerMessage("Invitation to " + frank.username() + " refused " + UUID.randomUUID());
    stubs.error("FriendshipAction", GqlErrorType.BAD_REQUEST, message.text());
    sendInvitation(page, erin, frank.username())
        .checkThatNotification(message)
        .table().row(frank.username()).checkThatStatus(FriendStatus.NOT_FRIEND);
  }

  @Test
  @DisplayName("При INTERNAL_ERROR виден общий текст и можно повторить Add")
  void internalErrorShowsFrontText(Page page, GqlStubs stubs, @User TestUser grace, @User TestUser heidi) {
    stubs.error("FriendshipAction", GqlErrorType.INTERNAL_ERROR, UUID.randomUUID().toString());
    sendInvitation(page, grace, heidi.username())
        .checkThatNotification(Notification.INVITATION_NOT_SENT)
        .table().row(heidi.username()).checkThatStatus(FriendStatus.NOT_FRIEND);
  }

  private PeoplePage sendInvitation(Page page, TestUser sender, String username) {
    PeoplePage people = PeopleLogin.open(page, sender).openTab(PeopleTab.ALL_PEOPLE).searchPeople(username);
    people.table().row(username).clickAdd();
    return people;
  }
}
